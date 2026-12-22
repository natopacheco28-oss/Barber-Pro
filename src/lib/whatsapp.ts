import { BarberNative, isNative, openExternalUrl } from './native';
import type { Appointment, Business, Client } from './types';
import { formatDateShort, formatTime12 } from './format';

export function normalizePhone(phone: string, defaultCountry = '52'): string {
  let digits = (phone || '').replace(/[^0-9]/g, '');
  if (digits.startsWith('00')) digits = digits.slice(2);
  if (digits.length === 10) digits = defaultCountry + digits;
  if (digits.startsWith('0') && digits.length === 11) digits = defaultCountry + digits.slice(1);
  if (digits.startsWith(defaultCountry + defaultCountry)) digits = digits.slice(defaultCountry.length);
  return digits;
}

export function confirmationMessage(clientName: string, businessName: string, service: string, date: string, time: string, barber: string): string {
  const barberLine = barber ? `\n💈 Barbero: ${barber}` : '';
  return `¡Hola, ${clientName}! 💈\n\nTe confirmamos que tu cita en ${businessName} ha sido agendada correctamente.\n\n✂️ Servicio: ${service}\n📅 Fecha: ${formatDateShort(date)}\n🕒 Hora: ${formatTime12(time)}${barberLine}\n\n¡Te esperamos!\n\nGracias por tu preferencia.`;
}

export function reminderMessage(clientName: string, businessName: string, service: string, date: string, time: string): string {
  return `¡Hola, ${clientName}! 💈\n\nTe recordamos que tienes una cita programada en ${businessName}.\n\n✂️ Servicio: ${service}\n📅 Fecha: ${formatDateShort(date)}\n🕒 Hora: ${formatTime12(time)}\n\n¡Te esperamos! No olvides tu cita.`;
}

export function appointmentConfirmation(appt: Appointment, business: Business): string {
  return confirmationMessage(appt.clientName, business.name.trim() || 'Barber Pro', appt.serviceNames, appt.date, appt.startTime, appt.barberName);
}

export function appointmentReminder(appt: Appointment, business: Business): string {
  return reminderMessage(appt.clientName, business.name.trim() || 'Barber Pro', appt.serviceNames, appt.date, appt.startTime);
}

export function clientGreeting(client: Client): string {
  return `¡Hola, ${client.fullName}! 💈`;
}

/** Abre WhatsApp con el mensaje listo; el usuario presiona ENVIAR. */
export async function openWhatsApp(phone: string, message: string): Promise<boolean> {
  const normalized = normalizePhone(phone);
  if (!normalized) return false;
  if (isNative()) {
    try {
      const res = await BarberNative.openWhatsApp({ phone: normalized, text: message, preferBusiness: true });
      if (res.opened) return true;
    } catch {
      // Continúa con el enlace web.
    }
  }
  const url = `https://wa.me/${normalized}?text=${encodeURIComponent(message)}`;
  await openExternalUrl(url);
  return true;
}
