import type { AppData, CashRegister } from './types';
import { uid } from './format';

export const APP_VERSION = '2.2.0';
export const APP_SCHEMA = 1;
export const DEFAULT_USER = 'nato';
export const SALT = 'BarberPro#SecureSalt#2026';
/** Hash SHA-256 de la clave por defecto (nunca se guarda la clave en texto). */
export const DEFAULT_HASH = '88437f23a7cc2f237458752d7195613075538ceb2ddd1f05eff6d8a4ee564eed';
/** Hash de claves por defecto de versiones de prueba; se migra a DEFAULT_HASH al cargar. */
const LEGACY_DEFAULT_HASHES = new Set([
  'c8fb1cf3b5ba869e56752916788395f217707c1b4bf3e750c7f53397b5a11744',
]);
export const STORAGE_KEY = 'barberpro_data_v1';
export const REMEMBER_KEY = 'barberpro_remember_v1';

export function defaultBusiness() {
  return {
    name: 'Barber Pro',
    address: '',
    phone: '',
    whatsapp: '',
    email: '',
    logo: '',
    currency: 'MXN',
    taxRate: 0,
    defaultDuration: 30,
    openTime: '09:00',
    closeTime: '20:00',
    lunchBreakEnabled: false,
    lunchStartTime: '14:00',
    lunchEndTime: '15:00',
    workingDays: '1,2,3,4,5,6',
    loyaltyEnabled: true,
  };
}

export function createDefaultData(): AppData {
  return {
    schema: APP_SCHEMA,
    auth: {
      username: DEFAULT_USER,
      passwordHash: DEFAULT_HASH,
      masterHash: DEFAULT_HASH,
    },
    business: defaultBusiness(),
    clients: [],
    services: [
      { id: uid(), name: 'Corte clásico', description: 'Corte de cabello', price: 150, durationMinutes: 30, category: 'General', isActive: true },
      { id: uid(), name: 'Corte + barba', description: 'Corte y arreglo de barba', price: 230, durationMinutes: 45, category: 'General', isActive: true },
      { id: uid(), name: 'Barba', description: 'Arreglo de barba', price: 80, durationMinutes: 20, category: 'General', isActive: true },
    ],
    barbers: [
      { id: uid(), name: 'Carlos', phone: '', specialties: 'Cortes clásicos', isActive: true, commissionType: 'PERCENT', commissionValue: 40 },
    ],
    appointments: [],
    sales: [],
    registers: [],
    notifications: [],
    rewards: [
      { id: uid(), name: 'Corte gratis', pointsRequired: 100, visitsRequired: 0, isActive: true },
    ],
    loyalty: { pointsPerVisit: 1, pointsPerPeso: 0.1, pointValue: 1, minRedeem: 50 },
    printer: { address: '', name: '', widthMm: 58, method: 'AUTO' },
    notificationPrefs: { enabled: true, minutesBefore: 30 },
    folioCount: 0,
  };
}

/** Normaliza un respaldo o dato guardado para tolerar versiones anteriores. */
export function normalizeData(raw: unknown): AppData | null {
  if (!raw || typeof raw !== 'object') return null;
  const r = raw as Partial<AppData>;
  if (!Array.isArray(r.clients) || !Array.isArray(r.services) || !Array.isArray(r.barbers)) return null;
  const base = createDefaultData();
  const auth = r.auth && r.auth.username && r.auth.passwordHash && r.auth.masterHash ? r.auth : base.auth;
  const authIsLegacy =
    String(auth.username).toLowerCase() === DEFAULT_USER &&
    LEGACY_DEFAULT_HASHES.has(String(auth.passwordHash));
  const business = { ...base.business, ...(r.business ?? {}) };
  return {
    schema: typeof r.schema === 'number' ? r.schema : APP_SCHEMA,
    auth: {
      username: String(auth.username),
      passwordHash: authIsLegacy ? DEFAULT_HASH : String(auth.passwordHash),
      masterHash: authIsLegacy ? DEFAULT_HASH : String(auth.masterHash),
    },
    business: {
      ...business,
      name: String(business.name ?? 'Barber Pro'),
      taxRate: Number(business.taxRate) || 0,
      defaultDuration: Number(business.defaultDuration) || 30,
      logo: typeof business.logo === 'string' ? business.logo : '',
    },
    clients: r.clients,
    services: r.services,
    barbers: r.barbers,
    appointments: Array.isArray(r.appointments) ? r.appointments : [],
    sales: Array.isArray(r.sales) ? r.sales : [],
    registers: Array.isArray(r.registers) ? r.registers : [],
    notifications: Array.isArray(r.notifications) ? r.notifications : [],
    rewards: Array.isArray(r.rewards) ? r.rewards : base.rewards,
    loyalty: { ...base.loyalty, ...(r.loyalty ?? {}) },
    printer: {
      ...base.printer,
      ...(r.printer ?? {}),
      widthMm: (r.printer?.widthMm === 80 ? 80 : 58) as 58 | 80,
      method: r.printer?.method === 'TEXT' ? 'TEXT' : 'AUTO',
    },
    notificationPrefs: { ...base.notificationPrefs, ...(r.notificationPrefs ?? {}) },
    folioCount: Number(r.folioCount) || 0,
  };
}

export function loadData(): AppData {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = normalizeData(JSON.parse(raw));
      if (parsed) return parsed;
    }
  } catch {
    // Datos corruptos: se usan los valores por defecto.
  }
  return createDefaultData();
}

export function saveData(data: AppData): void {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
  } catch {
    // Sin espacio o sin almacenamiento disponible.
  }
}

export function loadRemembered(): { username: string; password: string } | null {
  try {
    const raw = localStorage.getItem(REMEMBER_KEY);
    if (!raw) return null;
    const p = JSON.parse(raw) as { username?: string; password?: string };
    if (!p.username || !p.password) return null;
    return { username: p.username, password: p.password };
  } catch {
    return null;
  }
}

export function saveRemembered(username: string, password: string): void {
  try {
    localStorage.setItem(REMEMBER_KEY, JSON.stringify({ username, password }));
  } catch {
    // Sin almacenamiento.
  }
}

export function clearRemembered(): void {
  try {
    localStorage.removeItem(REMEMBER_KEY);
  } catch {
    // Sin almacenamiento.
  }
}

/** Datos de ejemplo para probar todas las funciones (no borra lo actual). */
export function addDemoData(data: AppData): AppData {
  const today = new Date();
  const iso = (offset: number) => {
    const d = new Date(today);
    d.setDate(d.getDate() + offset);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  };
  const service = data.services[0];
  const barber = data.barbers[0];
  const c1 = { id: uid(), fullName: 'Juan Pérez', phone: '5215512345678', preferences: 'Fade clásico', notes: '', visits: 4, totalSpent: 620, points: 62, createdAt: Date.now() - 86400000 * 30 };
  const c2 = { id: uid(), fullName: 'Miguel Ángel Hernández', phone: '5215587654321', preferences: 'Barba corta', notes: 'Cliente frecuente', visits: 2, totalSpent: 380, points: 38, createdAt: Date.now() - 86400000 * 12 };
  const c3 = { id: uid(), fullName: 'Luis Ramírez', phone: '5215599887766', preferences: 'Corte degradado', notes: '', visits: 1, totalSpent: 150, points: 15, createdAt: Date.now() - 86400000 * 3 };
  const price = (service?.price ?? 150) * 2;
  const folioN = data.folioCount + 1;
  const folio = `V-${String(folioN + 1).padStart(5, '0')}`;
  const sale = {
    id: uid(),
    folio,
    clientId: c1.id,
    clientName: c1.fullName,
    barberId: barber?.id ?? null,
    barberName: barber?.name ?? '',
    items: [service?.name ?? 'Corte clásico'],
    subtotal: price,
    total: price,
    method: 'Efectivo',
    received: price + 50,
    change: 50,
    pointsEarned: 15,
    createdAt: Date.now() - 3600000 * 2,
  };
  const appts = [
    {
      id: uid(), clientId: c1.id, clientName: c1.fullName, clientPhone: c1.phone,
      barberId: barber?.id ?? null, barberName: barber?.name ?? '',
      serviceIds: service ? [service.id] : [], serviceNames: service?.name ?? 'Corte clásico',
      date: iso(0), startTime: '10:00', durationMinutes: service?.durationMinutes ?? 30, price: service?.price ?? 150,
      status: 'CONFIRMED' as const, observations: '', createdAt: Date.now() - 1800000,
    },
    {
      id: uid(), clientId: c2.id, clientName: c2.fullName, clientPhone: c2.phone,
      barberId: barber?.id ?? null, barberName: barber?.name ?? '',
      serviceIds: service ? [service.id] : [], serviceNames: service?.name ?? 'Corte clásico',
      date: iso(0), startTime: '13:30', durationMinutes: service?.durationMinutes ?? 30, price: service?.price ?? 150,
      status: 'PENDING' as const, observations: 'Confirma por WhatsApp', createdAt: Date.now() - 900000,
    },
    {
      id: uid(), clientId: c3.id, clientName: c3.fullName, clientPhone: c3.phone,
      barberId: barber?.id ?? null, barberName: barber?.name ?? '',
      serviceIds: service ? [service.id] : [], serviceNames: service?.name ?? 'Corte clásico',
      date: iso(1), startTime: '17:00', durationMinutes: 30, price: service?.price ?? 150,
      status: 'PENDING' as const, observations: '', createdAt: Date.now() - 600000,
    },
  ];
  const register: CashRegister = {
    id: uid(),
    openedAt: Date.now() - 3600000 * 6,
    openingAmount: 500,
    status: 'OPEN',
    movements: [
      { id: uid(), type: 'SALE', amount: sale.total, description: `${sale.items[0]} · ${sale.folio}`, createdAt: sale.createdAt, saleId: sale.id },
    ],
  };
  return {
    ...data,
    clients: [...data.clients, ...(data.clients.some((c) => c.fullName === c1.fullName) ? [] : [c1, c2, c3])],
    appointments: [...data.appointments, ...appts],
    sales: [...data.sales, sale],
    registers: [...data.registers, register],
    folioCount: folioN + 1,
    notifications: [
      { id: uid(), type: 'APPOINTMENT', title: 'Cita de Juan Pérez', body: `${service?.name ?? 'Corte clásico'} · 10:00 AM`, createdAt: Date.now() - 1800000, read: false },
      ...data.notifications,
    ],
  };
}
