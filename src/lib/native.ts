import { Capacitor, registerPlugin } from '@capacitor/core';

export interface PrinterDevice {
  name: string;
  address: string;
  bonded: boolean;
}

export interface ReminderPayload {
  key: string;
  appointmentId: string;
  title: string;
  body: string;
  date: string;
  startTime: string;
  minutesBefore: number;
  triggerAt: number;
}

export interface PendingBellNotification {
  key: string;
  appointmentId: string;
  title: string;
  body: string;
  createdAt: number;
}

export interface BarberNativePlugin {
  whatsappStatus(): Promise<{ whatsapp: boolean; business: boolean }>;
  openWhatsApp(options: { phone: string; text: string; preferBusiness?: boolean }): Promise<{ opened: boolean; method: string }>;
  openExternal(options: { url: string }): Promise<void>;
  scanPrinters(): Promise<{ devices: PrinterDevice[] }>;
  pairPrinter(options: { address: string }): Promise<{ started: boolean }>;
  connectPrinter(options: { address: string }): Promise<{ connected: boolean }>;
  disconnectPrinter(): Promise<void>;
  printText(options: { text: string; width: number }): Promise<{ printed: boolean }>;
  printBitmap(options: { imageBase64: string; widthMm: number }): Promise<{ printed: boolean }>;
  getNotificationPermission(): Promise<{ granted: boolean }>;
  requestNotificationPermission(): Promise<{ granted: boolean }>;
  syncAppointmentReminders(options: { reminders: ReminderPayload[] }): Promise<{ scheduled: number }>;
  getPendingBellNotifications(): Promise<{ notifications: PendingBellNotification[] }>;
}

export const BarberNative = registerPlugin<BarberNativePlugin>('BarberNative');

export function isNative(): boolean {
  return Capacitor.isNativePlatform();
}

/** Abre una URL o esquema externo (WhatsApp Web, tel:, etc.). */
export async function openExternalUrl(url: string): Promise<void> {
  if (isNative()) {
    try {
      await BarberNative.openExternal({ url });
      return;
    } catch {
      // Si falla el plugin nativo, intenta con el navegador del WebView.
    }
  }
  window.open(url, '_blank', 'noopener,noreferrer');
}
