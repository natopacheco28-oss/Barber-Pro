import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import type {
  AppData,
  Appointment,
  AppointmentStatus,
  Barber,
  Business,
  Client,
  PrinterSettings,
  Reward,
  Sale,
  Service,
} from '../lib/types';
import {
  SALT,
  addDemoData,
  clearRemembered,
  createDefaultData,
  loadData,
  loadRemembered,
  normalizeData,
  saveData,
  saveRemembered,
} from '../lib/storage';
import { sha256Hex } from '../lib/crypto';
import { folio, todayISO, uid } from '../lib/format';
import { roundMoney } from '../lib/discount';
import { isNative } from '../lib/native';
import {
  clearFiredReminders,
  dueWebReminders,
  ensureNativeNotificationPermissionOnce,
  markReminderFired,
  planReminders,
  syncNativeReminders,
  takePendingBellNotifications,
} from '../lib/reminders';

export interface ToastItem {
  id: string;
  message: string;
  tone: 'success' | 'error' | 'info';
}

interface AppointmentInput {
  clientId: string | null;
  clientName: string;
  clientPhone: string;
  barberId: string | null;
  serviceIds: string[];
  date: string;
  startTime: string;
  observations: string;
}

interface SaleInput {
  concept: string;
  /** Monto antes del descuento. */
  total: number;
  /** Descuento en dinero (0 si no hay). */
  discount?: number;
  method: string;
  received?: number;
  change?: number;
  clientId: string | null;
  barberId: string | null;
}

interface QuickAttentionInput {
  clientId: string | null;
  walkIn: boolean;
  walkInName: string;
  serviceIds: string[];
  barberId: string | null;
  method: string;
  /** Descuento en dinero (0 si no hay). */
  discount: number;
  received?: number;
  change?: number;
}

interface AppContextValue {
  data: AppData;
  loaded: boolean;
  sessionChecked: boolean;
  user: string | null;
  toasts: ToastItem[];
  toast: (message: string, tone?: ToastItem['tone']) => void;
  dismissToast: (id: string) => void;
  login: (username: string, password: string, remember: boolean) => Promise<string | null>;
  logout: () => void;
  verifyMaster: (key: string) => Promise<boolean>;
  changeCredentials: (master: string, username: string, password: string) => Promise<string | null>;
  factoryReset: (master: string) => Promise<string | null>;
  addDemo: (master: string) => Promise<string | null>;
  replaceData: (incoming: AppData) => boolean;
  saveClient: (input: { id?: string; fullName: string; phone: string; preferences: string; notes: string }) => Client;
  deleteClient: (id: string) => void;
  saveService: (input: Omit<Service, 'id'> & { id?: string }) => Service;
  deleteService: (id: string) => void;
  saveBarber: (input: Omit<Barber, 'id'> & { id?: string }) => Barber;
  deleteBarber: (id: string) => void;
  createAppointment: (input: AppointmentInput) => Appointment;
  setAppointmentStatus: (id: string, status: AppointmentStatus) => void;
  deleteAppointment: (id: string) => void;
  paySale: (input: SaleInput) => Sale;
  quickAttention: (input: QuickAttentionInput) => { sale: Sale; appointment: Appointment | null };
  openRegister: (amount: number) => void;
  closeRegister: (closing: number) => void;
  updateLoyalty: (rule: AppData['loyalty']) => void;
  saveReward: (input: Omit<Reward, 'id'> & { id?: string }) => void;
  deleteReward: (id: string) => void;
  updateBusiness: (patch: Partial<Business>) => void;
  updatePrinter: (patch: Partial<PrinterSettings>) => void;
  updateNotificationPrefs: (patch: Partial<AppData['notificationPrefs']>) => void;
  markAllNotificationsRead: () => void;
  markNotificationRead: (id: string) => void;
  pushNotification: (
    type: AppData['notifications'][number]['type'],
    title: string,
    body: string,
    meta?: { key?: string; appointmentId?: string },
  ) => void;
  ingestReminder: (item: { key: string; appointmentId: string; title: string; body: string; createdAt?: number }) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

function systemNotice(title: string, body: string): void {
  try {
    if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      new Notification(title, { body });
    }
  } catch {
    // Sin notificaciones del sistema disponibles.
  }
}

export function AppProvider({ children }: { children: ReactNode }) {
  const [data, setData] = useState<AppData>(() => createDefaultData());
  const [loaded, setLoaded] = useState(false);
  const [sessionChecked, setSessionChecked] = useState(false);
  const [user, setUser] = useState<string | null>(null);
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const dataRef = useRef(data);
  dataRef.current = data;

  useEffect(() => {
    const initial = loadData();
    setData(initial);
    dataRef.current = initial;
    setLoaded(true);
  }, []);

  useEffect(() => {
    if (loaded) saveData(data);
  }, [data, loaded]);

  // Sesión recordada: solo entra si las credenciales siguen siendo válidas.
  useEffect(() => {
    if (!loaded) return;
    const remembered = loadRemembered();
    if (!remembered) {
      setSessionChecked(true);
      return;
    }
    (async () => {
      const hash = await sha256Hex(SALT + remembered.password);
      const valid =
        remembered.username.trim().toLowerCase() === data.auth.username.toLowerCase() &&
        hash === data.auth.passwordHash;
      if (valid) setUser(data.auth.username);
      setSessionChecked(true);
    })();
  }, [loaded, data.auth]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const toast = useCallback(
    (message: string, tone: ToastItem['tone'] = 'success') => {
      const id = uid();
      setToasts((prev) => [...prev.slice(-2), { id, message, tone }]);
      window.setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 2800);
    },
    [],
  );

  const login = useCallback(async (username: string, password: string, remember: boolean): Promise<string | null> => {
    const cleanUser = username.trim();
    if (!cleanUser) return 'Escribe tu usuario';
    if (!password) return 'Escribe tu contraseña';
    const current = dataRef.current;
    if (cleanUser.toLowerCase() !== current.auth.username.toLowerCase()) {
      return 'Usuario o contraseña incorrectos';
    }
    const hash = await sha256Hex(SALT + password);
    const hashNoSalt = await sha256Hex(password);
    if (hash !== current.auth.passwordHash && hashNoSalt !== current.auth.passwordHash) return 'Usuario o contraseña incorrectos';
    if (remember) saveRemembered(cleanUser, password);
    else clearRemembered();
    setUser(current.auth.username);
    return null;
  }, []);

  const logout = useCallback(() => {
    setUser(null);
  }, []);

  const verifyMaster = useCallback(async (key: string): Promise<boolean> => {
    if (!key) return false;
    const hash = await sha256Hex(SALT + key);
    const hashNoSalt = await sha256Hex(key);
    return hash === dataRef.current.auth.masterHash || hashNoSalt === dataRef.current.auth.masterHash;
  }, []);

  const changeCredentials = useCallback(async (master: string, username: string, password: string): Promise<string | null> => {
    if (!(await verifyMaster(master))) return 'Contraseña maestra incorrecta';
    const cleanUser = username.trim();
    if (cleanUser.length < 3) return 'El usuario debe tener al menos 3 caracteres';
    if (password.length < 4) return 'La contraseña debe tener al menos 4 caracteres';
    const passwordHash = await sha256Hex(SALT + password);
    // La sesión recordada anterior ya no sirve con la contraseña nueva.
    clearRemembered();
    setData((prev) => ({ ...prev, auth: { ...prev.auth, username: cleanUser, passwordHash } }));
    setUser(cleanUser);
    return null;
  }, [verifyMaster]);

  const factoryReset = useCallback(async (master: string): Promise<string | null> => {
    if (!(await verifyMaster(master))) return 'Contraseña maestra incorrecta';
    clearRemembered();
    clearFiredReminders();
    const fresh = createDefaultData();
    saveData(fresh);
    setData(fresh);
    dataRef.current = fresh;
    setUser(null);
    return null;
  }, [verifyMaster]);

  const addDemo = useCallback(async (master: string): Promise<string | null> => {
    if (!(await verifyMaster(master))) return 'Contraseña maestra incorrecta';
    setData((prev) => addDemoData(prev));
    return null;
  }, [verifyMaster]);

  const replaceData = useCallback((incoming: AppData): boolean => {
    const normalized = normalizeData(incoming);
    if (!normalized) return false;
    saveData(normalized);
    setData(normalized);
    dataRef.current = normalized;
    return true;
  }, []);

  const pushNotification = useCallback<AppContextValue['pushNotification']>((type, title, body, meta) => {
    if (meta?.key) markReminderFired(meta.key);
    setData((prev) => {
      if (meta?.key && prev.notifications.some((n) => n.key === meta.key)) return prev;
      return {
        ...prev,
        notifications: [
          { id: uid(), type, title, body, createdAt: Date.now(), read: false, ...(meta ?? {}) },
          ...prev.notifications,
        ].slice(0, 120),
      };
    });
    systemNotice(title, body);
  }, []);

  /** Agrega a la campanita un aviso que ya mostró Android (sin duplicar la notificación del sistema). */
  const ingestReminder = useCallback<AppContextValue['ingestReminder']>((item) => {
    if (item.key) markReminderFired(item.key);
    setData((prev) => {
      if (item.key && prev.notifications.some((n) => n.key === item.key)) return prev;
      return {
        ...prev,
        notifications: [
          {
            id: uid(),
            type: 'REMINDER' as const,
            title: item.title,
            body: item.body,
            createdAt: item.createdAt ?? Date.now(),
            read: false,
            key: item.key,
            appointmentId: item.appointmentId,
          },
          ...prev.notifications,
        ].slice(0, 120),
      };
    });
  }, []);

  // Android: programa las alarmas locales de las citas futuras.
  useEffect(() => {
    if (!loaded || !isNative()) return;
    let cancelled = false;
    async function sync() {
      // Primero incorpora avisos ya disparados para no volver a programarlos.
      const pending = await takePendingBellNotifications();
      if (cancelled) return;
      for (const item of pending) ingestReminder(item);
      const reminders = planReminders(dataRef.current);
      await syncNativeReminders(reminders);
      if (reminders.length > 0) void ensureNativeNotificationPermissionOnce();
    }
    void sync();
    // Al volver a la app se recalcula la hora local (cambios de hora o zona).
    const onVisible = () => {
      if (document.visibilityState === 'visible') void sync();
    };
    document.addEventListener('visibilitychange', onVisible);
    window.addEventListener('focus', onVisible);
    return () => {
      cancelled = true;
      document.removeEventListener('visibilitychange', onVisible);
      window.removeEventListener('focus', onVisible);
    };
    // Solo se reprograma cuando cambian las citas o los ajustes de aviso.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [loaded, data.appointments, data.notificationPrefs]);

  // Android: pasa a la campanita los avisos que sonaron con la app cerrada.
  useEffect(() => {
    if (!loaded || !isNative()) return;
    let cancelled = false;
    async function poll() {
      const pending = await takePendingBellNotifications();
      if (cancelled) return;
      for (const item of pending) ingestReminder(item);
    }
    void poll();
    const timer = window.setInterval(() => {
      if (document.visibilityState !== 'hidden') void poll();
    }, 15000);
    const onVisible = () => {
      if (document.visibilityState === 'visible') void poll();
    };
    document.addEventListener('visibilitychange', onVisible);
    window.addEventListener('focus', onVisible);
    return () => {
      cancelled = true;
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', onVisible);
      window.removeEventListener('focus', onVisible);
    };
  }, [loaded, ingestReminder]);

  // Web: avisos con la pestaña abierta (campanita y notificación del navegador).
  useEffect(() => {
    if (!loaded || isNative()) return;
    function check() {
      const now = Date.now();
      for (const item of dueWebReminders(dataRef.current, now)) {
        markReminderFired(item.key);
        ingestReminder({ ...item, createdAt: now });
        systemNotice(item.title, item.body);
      }
    }
    check();
    const timer = window.setInterval(check, 15000);
    const onVisible = () => {
      if (document.visibilityState === 'visible') check();
    };
    document.addEventListener('visibilitychange', onVisible);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', onVisible);
    };
  }, [loaded, ingestReminder]);

  const saveClient = useCallback<AppContextValue['saveClient']>((input) => {
    const existing = input.id ? dataRef.current.clients.find((c) => c.id === input.id) : undefined;
    if (existing) {
      const updated: Client = {
        ...existing,
        fullName: input.fullName.trim(),
        phone: input.phone.trim(),
        preferences: input.preferences.trim(),
        notes: input.notes.trim(),
      };
      setData((prev) => ({ ...prev, clients: prev.clients.map((c) => (c.id === updated.id ? updated : c)) }));
      return updated;
    }
    const created: Client = {
      id: uid(),
      fullName: input.fullName.trim(),
      phone: input.phone.trim(),
      preferences: input.preferences.trim(),
      notes: input.notes.trim(),
      visits: 0,
      totalSpent: 0,
      points: 0,
      createdAt: Date.now(),
    };
    setData((prev) => ({ ...prev, clients: [created, ...prev.clients] }));
    return created;
  }, []);

  const deleteClient = useCallback((id: string) => {
    setData((prev) => ({ ...prev, clients: prev.clients.filter((c) => c.id !== id) }));
  }, []);

  const saveService = useCallback<AppContextValue['saveService']>((input) => {
    if (input.id && dataRef.current.services.some((s) => s.id === input.id)) {
      const updated: Service = {
        id: input.id,
        name: input.name.trim(),
        description: input.description.trim(),
        price: Math.max(0, input.price),
        durationMinutes: Math.max(0, Math.round(input.durationMinutes)),
        category: input.category.trim() || 'General',
        isActive: input.isActive,
      };
      setData((prev) => ({ ...prev, services: prev.services.map((s) => (s.id === updated.id ? updated : s)) }));
      return updated;
    }
    const created: Service = {
      id: uid(),
      name: input.name.trim(),
      description: input.description.trim(),
      price: Math.max(0, input.price),
      durationMinutes: Math.max(0, Math.round(input.durationMinutes)),
      category: input.category.trim() || 'General',
      isActive: input.isActive,
    };
    setData((prev) => ({ ...prev, services: [...prev.services, created] }));
    return created;
  }, []);

  const deleteService = useCallback((id: string) => {
    setData((prev) => ({ ...prev, services: prev.services.filter((s) => s.id !== id) }));
  }, []);

  const saveBarber = useCallback<AppContextValue['saveBarber']>((input) => {
    const base = {
      name: input.name.trim(),
      phone: input.phone.trim(),
      specialties: input.specialties.trim(),
      isActive: input.isActive,
      commissionType: input.commissionType,
      commissionValue: Math.max(0, input.commissionValue),
    };
    if (input.id && dataRef.current.barbers.some((b) => b.id === input.id)) {
      const updated: Barber = { id: input.id, ...base };
      setData((prev) => ({ ...prev, barbers: prev.barbers.map((b) => (b.id === updated.id ? updated : b)) }));
      return updated;
    }
    const created: Barber = { id: uid(), ...base };
    setData((prev) => ({ ...prev, barbers: [...prev.barbers, created] }));
    return created;
  }, []);

  const deleteBarber = useCallback((id: string) => {
    setData((prev) => ({ ...prev, barbers: prev.barbers.filter((b) => b.id !== id) }));
  }, []);

  const createAppointment = useCallback<AppContextValue['createAppointment']>((input) => {
    const current = dataRef.current;
    const services = current.services.filter((s) => input.serviceIds.includes(s.id));
    const duration = services.reduce((sum, s) => sum + (s.durationMinutes > 0 ? s.durationMinutes : current.business.defaultDuration), 0);
    const price = services.reduce((sum, s) => sum + s.price, 0);
    const barber = current.barbers.find((b) => b.id === input.barberId);
    let client = input.clientId ? current.clients.find((c) => c.id === input.clientId) : undefined;
    const clientName = (client?.fullName ?? input.clientName).trim();
    const clientPhone = (client?.phone ?? input.clientPhone).trim();
    if (!client && clientName) {
      // Cliente nuevo: se registra automáticamente con los datos de la cita.
      client = {
        id: uid(),
        fullName: clientName,
        phone: clientPhone,
        preferences: '',
        notes: '',
        visits: 0,
        totalSpent: 0,
        points: 0,
        createdAt: Date.now(),
      };
      const createdClient = client;
      setData((prev) => ({ ...prev, clients: [createdClient, ...prev.clients] }));
    }
    const appt: Appointment = {
      id: uid(),
      clientId: client?.id ?? null,
      clientName,
      clientPhone,
      barberId: barber?.id ?? null,
      barberName: barber?.name ?? '',
      serviceIds: services.map((s) => s.id),
      serviceNames: services.map((s) => s.name).join(', ') || 'Servicio',
      date: input.date,
      startTime: input.startTime,
      durationMinutes: duration || current.business.defaultDuration,
      price,
      status: 'PENDING',
      observations: input.observations.trim(),
      createdAt: Date.now(),
    };
    setData((prev) => ({
      ...prev,
      appointments: [...prev.appointments, appt],
      notifications: [
        {
          id: uid(),
          type: 'APPOINTMENT' as const,
          title: `Nueva cita: ${clientName || 'Cliente'}`,
          body: `${appt.serviceNames} · ${appt.date} ${appt.startTime}`,
          createdAt: Date.now(),
          read: false,
        },
        ...prev.notifications,
      ].slice(0, 120),
    }));
    return appt;
  }, []);

  const setAppointmentStatus = useCallback((id: string, status: AppointmentStatus) => {
    setData((prev) => ({
      ...prev,
      appointments: prev.appointments.map((a) => (a.id === id ? { ...a, status } : a)),
    }));
  }, []);

  const deleteAppointment = useCallback((id: string) => {
    setData((prev) => ({ ...prev, appointments: prev.appointments.filter((a) => a.id !== id) }));
  }, []);

  const paySale = useCallback<AppContextValue['paySale']>((input) => {
    const current = dataRef.current;
    const barber = current.barbers.find((b) => b.id === input.barberId);
    const client = current.clients.find((c) => c.id === input.clientId);
    const subtotal = roundMoney(Math.max(0, input.total));
    const discount = roundMoney(Math.max(0, Math.min(subtotal, input.discount ?? 0)));
    const total = roundMoney(subtotal - discount);
    let pointsEarned = 0;
    if (current.business.loyaltyEnabled && client) {
      pointsEarned = current.loyalty.pointsPerVisit + Math.floor(total * current.loyalty.pointsPerPeso);
    }
    const count = current.folioCount + 1;
    const sale: Sale = {
      id: uid(),
      folio: folio('V', count),
      clientId: client?.id ?? null,
      clientName: client?.fullName ?? '',
      barberId: barber?.id ?? null,
      barberName: barber?.name ?? '',
      items: [input.concept.trim()],
      subtotal,
      ...(discount > 0 ? { discount } : {}),
      total,
      method: input.method,
      received: input.method === 'Efectivo' ? input.received : undefined,
      change: input.method === 'Efectivo' ? input.change : undefined,
      pointsEarned,
      createdAt: Date.now(),
    };
    setData((prev) => {
      const openReg = prev.registers.find((r) => r.status === 'OPEN');
      const registers = openReg
        ? prev.registers.map((r) =>
            r.id === openReg.id
              ? {
                  ...r,
                  movements: [
                    ...r.movements,
                    { id: uid(), type: 'SALE' as const, amount: sale.total, description: `${input.concept.trim()} · ${sale.folio}`, createdAt: sale.createdAt, saleId: sale.id },
                  ],
                }
              : r,
          )
        : prev.registers;
      const clients = client
        ? prev.clients.map((c) =>
            c.id === client.id
              ? { ...c, visits: c.visits + 1, totalSpent: c.totalSpent + sale.total, points: c.points + pointsEarned }
              : c,
          )
        : prev.clients;
      return {
        ...prev,
        sales: [sale, ...prev.sales],
        registers,
        clients,
        folioCount: count,
        notifications: [
          {
            id: uid(),
            type: 'SALE' as const,
            title: `Venta ${sale.folio}`,
            body: `${input.concept.trim()} · ${input.method}`,
            createdAt: Date.now(),
            read: false,
          },
          ...prev.notifications,
        ].slice(0, 120),
      };
    });
    systemNotice(`Venta ${sale.folio}`, `${input.concept.trim()} registrada`);
    return sale;
  }, []);

  /** Cobro express: servicios + barbero + descuento en un solo paso. */
  const quickAttention = useCallback<AppContextValue['quickAttention']>((input) => {
    const current = dataRef.current;
    const services = current.services.filter((s) => input.serviceIds.includes(s.id));
    if (services.length === 0) throw new Error('Selecciona al menos un servicio');
    const barber = current.barbers.find((b) => b.id === input.barberId);
    const client = input.walkIn ? undefined : current.clients.find((c) => c.id === input.clientId);
    if (!input.walkIn && !client) throw new Error('Selecciona un cliente');
    const clientName = input.walkIn ? input.walkInName.trim() || 'Cliente no registrado' : (client?.fullName ?? '');
    const serviceNames = services.map((s) => s.name).join(', ');
    const subtotal = roundMoney(services.reduce((sum, s) => sum + s.price, 0));
    const discount = roundMoney(Math.max(0, Math.min(subtotal, input.discount)));
    const total = roundMoney(subtotal - discount);
    const duration = services.reduce(
      (sum, s) => sum + (s.durationMinutes > 0 ? s.durationMinutes : current.business.defaultDuration),
      0,
    );
    const now = Date.now();
    const currentDate = new Date(now);
    const startTime = `${String(currentDate.getHours()).padStart(2, '0')}:${String(currentDate.getMinutes()).padStart(2, '0')}`;
    let pointsEarned = 0;
    if (current.business.loyaltyEnabled && client) {
      pointsEarned = current.loyalty.pointsPerVisit + Math.floor(total * current.loyalty.pointsPerPeso);
    }
    const count = current.folioCount + 1;
    const appointment: Appointment | null = client
      ? {
          id: uid(),
          clientId: client.id,
          clientName: client.fullName,
          clientPhone: client.phone,
          barberId: barber?.id ?? null,
          barberName: barber?.name ?? '',
          serviceIds: services.map((s) => s.id),
          serviceNames,
          date: todayISO(currentDate),
          startTime,
          durationMinutes: duration || current.business.defaultDuration,
          price: total,
          status: 'FINISHED',
          observations: 'Atención rápida',
          createdAt: now,
        }
      : null;
    const sale: Sale = {
      id: uid(),
      folio: folio('V', count),
      clientId: client?.id ?? null,
      clientName,
      barberId: barber?.id ?? null,
      barberName: barber?.name ?? '',
      items: [serviceNames],
      subtotal,
      ...(discount > 0 ? { discount } : {}),
      total,
      method: input.method,
      received: input.method === 'Efectivo' ? input.received : undefined,
      change: input.method === 'Efectivo' ? input.change : undefined,
      pointsEarned,
      createdAt: now,
    };
    setData((prev) => {
      const openReg = prev.registers.find((r) => r.status === 'OPEN');
      const registers = openReg
        ? prev.registers.map((r) =>
            r.id === openReg.id
              ? {
                  ...r,
                  movements: [
                    ...r.movements,
                    {
                      id: uid(),
                      type: 'SALE' as const,
                      amount: sale.total,
                      description: `${serviceNames} · ${sale.folio}`,
                      createdAt: sale.createdAt,
                      saleId: sale.id,
                    },
                  ],
                }
              : r,
          )
        : prev.registers;
      const clients = client
        ? prev.clients.map((c) =>
            c.id === client.id
              ? { ...c, visits: c.visits + 1, totalSpent: c.totalSpent + sale.total, points: c.points + pointsEarned }
              : c,
          )
        : prev.clients;
      return {
        ...prev,
        sales: [sale, ...prev.sales],
        appointments: appointment ? [...prev.appointments, appointment] : prev.appointments,
        registers,
        clients,
        folioCount: count,
        notifications: [
          {
            id: uid(),
            type: 'SALE' as const,
            title: `Atención rápida: ${clientName}`,
            body: `${serviceNames} · ${input.method}`,
            createdAt: now,
            read: false,
          },
          ...prev.notifications,
        ].slice(0, 120),
      };
    });
    systemNotice(`Venta ${sale.folio}`, `${serviceNames} registrada`);
    return { sale, appointment };
  }, []);

  const openRegister = useCallback((amount: number) => {
    setData((prev) => ({
      ...prev,
      registers: [
        ...prev.registers,
        { id: uid(), openedAt: Date.now(), openingAmount: Math.max(0, amount), status: 'OPEN', movements: [] },
      ],
    }));
  }, []);

  const closeRegister = useCallback((closing: number) => {
    setData((prev) => ({
      ...prev,
      registers: prev.registers.map((r) =>
        r.status === 'OPEN' ? { ...r, status: 'CLOSED', closedAt: Date.now(), closingAmount: Math.max(0, closing) } : r,
      ),
    }));
  }, []);

  const updateLoyalty = useCallback((rule: AppData['loyalty']) => {
    setData((prev) => ({ ...prev, loyalty: rule }));
  }, []);

  const saveReward = useCallback<AppContextValue['saveReward']>((input) => {
    setData((prev) => {
      if (input.id && prev.rewards.some((r) => r.id === input.id)) {
        return {
          ...prev,
          rewards: prev.rewards.map((r) =>
            r.id === input.id
              ? { ...r, name: input.name.trim(), pointsRequired: Math.max(0, Math.round(input.pointsRequired)), visitsRequired: Math.max(0, Math.round(input.visitsRequired)), isActive: input.isActive }
              : r,
          ),
        };
      }
      return {
        ...prev,
        rewards: [
          ...prev.rewards,
          { id: uid(), name: input.name.trim(), pointsRequired: Math.max(0, Math.round(input.pointsRequired)), visitsRequired: Math.max(0, Math.round(input.visitsRequired)), isActive: input.isActive },
        ],
      };
    });
  }, []);

  const deleteReward = useCallback((id: string) => {
    setData((prev) => ({ ...prev, rewards: prev.rewards.filter((r) => r.id !== id) }));
  }, []);

  const updateBusiness = useCallback((patch: Partial<Business>) => {
    setData((prev) => ({ ...prev, business: { ...prev.business, ...patch } }));
  }, []);

  const updatePrinter = useCallback((patch: Partial<PrinterSettings>) => {
    setData((prev) => ({ ...prev, printer: { ...prev.printer, ...patch } }));
  }, []);

  const updateNotificationPrefs = useCallback((patch: Partial<AppData['notificationPrefs']>) => {
    setData((prev) => ({ ...prev, notificationPrefs: { ...prev.notificationPrefs, ...patch } }));
  }, []);

  const markAllNotificationsRead = useCallback(() => {
    setData((prev) => ({ ...prev, notifications: prev.notifications.map((n) => ({ ...n, read: true })) }));
  }, []);

  const markNotificationRead = useCallback((id: string) => {
    setData((prev) => ({
      ...prev,
      notifications: prev.notifications.map((n) => (n.id === id ? { ...n, read: true } : n)),
    }));
  }, []);

  const value: AppContextValue = {
    data,
    loaded,
    sessionChecked,
    user,
    toasts,
    toast,
    dismissToast,
    login,
    logout,
    verifyMaster,
    changeCredentials,
    factoryReset,
    addDemo,
    replaceData,
    saveClient,
    deleteClient,
    saveService,
    deleteService,
    saveBarber,
    deleteBarber,
    createAppointment,
    setAppointmentStatus,
    deleteAppointment,
    paySale,
    quickAttention,
    openRegister,
    closeRegister,
    updateLoyalty,
    saveReward,
    deleteReward,
    updateBusiness,
    updatePrinter,
    updateNotificationPrefs,
    markAllNotificationsRead,
    markNotificationRead,
    pushNotification,
    ingestReminder,
  };

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp debe usarse dentro de AppProvider');
  return ctx;
}
