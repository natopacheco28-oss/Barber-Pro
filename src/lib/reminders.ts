import { BarberNative, isNative } from './native';
import type { AppData, Appointment } from './types';
import { formatTime12 } from './format';

const FIRED_KEY = 'barberpro_fired_reminders_v1';
const ASKED_KEY = 'barberpro_notif_requested_v1';

export interface ReminderPlan {
  key: string;
  appointmentId: string;
  title: string;
  body: string;
  date: string;
  startTime: string;
  minutesBefore: number;
  triggerAt: number;
}

export interface PendingBellItem {
  key: string;
  appointmentId: string;
  title: string;
  body: string;
  createdAt: number;
}

function loadFired(): string[] {
  try {
    const raw = localStorage.getItem(FIRED_KEY);
    const parsed: unknown = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed.filter((x): x is string => typeof x === 'string') : [];
  } catch {
    return [];
  }
}

export function markReminderFired(key: string): void {
  if (!key) return;
  try {
    const list = loadFired();
    if (list.includes(key)) return;
    list.push(key);
    localStorage.setItem(FIRED_KEY, JSON.stringify(list.slice(-300)));
  } catch {
    // Sin almacenamiento disponible.
  }
}

export function clearFiredReminders(): void {
  try {
    localStorage.removeItem(FIRED_KEY);
  } catch {
    // Sin almacenamiento disponible.
  }
}

function appointmentStart(appt: Appointment): number {
  const [h, m] = appt.startTime.split(':').map(Number);
  const [y, mo, d] = appt.date.split('-').map(Number);
  if (!y || !mo || !d) return NaN;
  return new Date(y, mo - 1, d, h || 0, m || 0, 0, 0).getTime();
}

function reminderTitle(appt: Appointment): string {
  return `Cita de ${appt.clientName || 'Cliente'}`;
}

function reminderBody(appt: Appointment): string {
  const parts = [appt.serviceNames, formatTime12(appt.startTime)];
  if (appt.barberName.trim()) parts.push(appt.barberName.trim());
  return parts.filter(Boolean).join(' · ');
}

function reminderKey(appt: Appointment, minutesBefore: number): string {
  return `${appt.id}|${appt.date}|${appt.startTime}|${minutesBefore}`;
}

/** Avisos futuros que se deben programar en Android. */
export function planReminders(data: AppData, now = Date.now()): ReminderPlan[] {
  if (!data.notificationPrefs.enabled) return [];
  const minutes = data.notificationPrefs.minutesBefore;
  const fired = new Set(loadFired());
  const plan: ReminderPlan[] = [];
  for (const appt of data.appointments) {
    if (appt.status !== 'PENDING' && appt.status !== 'CONFIRMED') continue;
    const start = appointmentStart(appt);
    if (!Number.isFinite(start) || start <= now) continue;
    const key = reminderKey(appt, minutes);
    if (fired.has(key)) continue;
    let triggerAt = start - minutes * 60000;
    // Si el aviso ya venció pero la cita sigue siendo futura, avisa enseguida.
    if (triggerAt <= now) triggerAt = now + 2000;
    plan.push({
      key,
      appointmentId: appt.id,
      title: reminderTitle(appt),
      body: reminderBody(appt),
      date: appt.date,
      startTime: appt.startTime,
      minutesBefore: minutes,
      triggerAt,
    });
  }
  return plan;
}

/** Avisos que ya tocan ahora (vista previa web, sin alarmas nativas). */
export function dueWebReminders(data: AppData, now = Date.now()): ReminderPlan[] {
  if (!data.notificationPrefs.enabled) return [];
  const minutes = data.notificationPrefs.minutesBefore;
  const fired = new Set(loadFired());
  const due: ReminderPlan[] = [];
  for (const appt of data.appointments) {
    if (appt.status !== 'PENDING' && appt.status !== 'CONFIRMED') continue;
    const start = appointmentStart(appt);
    if (!Number.isFinite(start) || start <= now) continue;
    const key = reminderKey(appt, minutes);
    if (fired.has(key)) continue;
    if (start - minutes * 60000 <= now) {
      due.push({
        key,
        appointmentId: appt.id,
        title: reminderTitle(appt),
        body: reminderBody(appt),
        date: appt.date,
        startTime: appt.startTime,
        minutesBefore: minutes,
        triggerAt: start - minutes * 60000,
      });
    }
  }
  return due;
}

/** Envía la lista de avisos al programador nativo de Android. */
export async function syncNativeReminders(reminders: ReminderPlan[]): Promise<void> {
  if (!isNative()) return;
  try {
    await BarberNative.syncAppointmentReminders({ reminders });
  } catch {
    // Si el plugin falla, la campanita sigue funcionando en la web.
  }
}

/** Lee los avisos que sonaron con la app cerrada y los borra de la cola nativa. */
export async function takePendingBellNotifications(): Promise<PendingBellItem[]> {
  if (!isNative()) return [];
  try {
    const res = await BarberNative.getPendingBellNotifications();
    if (!Array.isArray(res.notifications)) return [];
    return res.notifications
      .filter((n) => n && typeof n.appointmentId === 'string')
      .map((n) => ({
        key: typeof n.key === 'string' ? n.key : '',
        appointmentId: n.appointmentId,
        title: n.title || 'Recordatorio de cita',
        body: n.body || '',
        createdAt: Number(n.createdAt) || Date.now(),
      }));
  } catch {
    return [];
  }
}

export type SystemPermission = 'granted' | 'denied' | 'prompt' | 'unsupported';

export async function getSystemNotificationPermission(): Promise<SystemPermission> {
  if (isNative()) {
    try {
      const res = await BarberNative.getNotificationPermission();
      return res.granted ? 'granted' : 'prompt';
    } catch {
      return 'unsupported';
    }
  }
  if (typeof Notification === 'undefined') return 'unsupported';
  const perm = Notification.permission;
  return perm === 'granted' ? 'granted' : perm === 'denied' ? 'denied' : 'prompt';
}

export async function requestSystemNotificationPermission(): Promise<boolean> {
  if (isNative()) {
    try {
      const res = await BarberNative.requestNotificationPermission();
      return !!res.granted;
    } catch {
      return false;
    }
  }
  if (typeof Notification === 'undefined') return false;
  if (Notification.permission === 'granted') return true;
  try {
    return (await Notification.requestPermission()) === 'granted';
  } catch {
    return false;
  }
}

/** En Android pide el permiso una sola vez cuando hay citas por avisar. */
export async function ensureNativeNotificationPermissionOnce(): Promise<boolean> {
  if (!isNative()) return false;
  try {
    if (localStorage.getItem(ASKED_KEY)) return false;
  } catch {
    // Sin almacenamiento: se pide igual.
  }
  try {
    const current = await BarberNative.getNotificationPermission();
    if (current.granted) return true;
    const res = await BarberNative.requestNotificationPermission();
    // Solo se marca como pedido si la petición terminó; si falla, se reintenta después.
    try {
      localStorage.setItem(ASKED_KEY, '1');
    } catch {
      // Sin almacenamiento.
    }
    return !!res.granted;
  } catch {
    return false;
  }
}
