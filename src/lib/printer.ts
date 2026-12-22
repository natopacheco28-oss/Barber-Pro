import { BarberNative, isNative } from './native';
import type { AppData, Appointment, Sale } from './types';
import { formatDateShort, formatTime12, money, todayISO } from './format';

function clean(value: string): string {
  return (value || '').replace(/\u00A0/g, ' ').replace(/\t/g, ' ').replace(/\r/g, '');
}

function rule(width: number): string {
  return '-'.repeat(width);
}

function center(text: string, width: number): string {
  const line = clean(text);
  if (line.length > width) return wrapLine(line, width).map((l) => center(l, width)).join('\n');
  const pad = Math.max(0, Math.floor((width - line.length) / 2));
  return `${' '.repeat(pad)}${line}`;
}

function pair(left: string, right: string, width: number): string {
  const l = clean(left);
  const r = clean(right);
  const space = Math.max(1, width - l.length - r.length);
  if (l.length + r.length >= width) return `${l}\n${r.padStart(width)}`;
  return `${l}${' '.repeat(space)}${r}`;
}

function wrapLine(text: string, width: number): string[] {
  const out: string[] = [];
  let current = '';
  for (const word of clean(text).split(' ')) {
    if (!current) {
      if (word.length <= width) current = word;
      else {
        let rest = word;
        while (rest.length > width) {
          out.push(rest.slice(0, width));
          rest = rest.slice(width);
        }
        current = rest;
      }
    } else if (current.length + 1 + word.length <= width) {
      current += ` ${word}`;
    } else {
      out.push(current);
      if (word.length <= width) current = word;
      else {
        let rest = word;
        while (rest.length > width) {
          out.push(rest.slice(0, width));
          rest = rest.slice(width);
        }
        current = rest;
      }
    }
  }
  if (current || out.length === 0) out.push(current);
  return out;
}

function widthFor(paperMm: number): number {
  return paperMm === 80 ? 48 : 32;
}

function header(data: AppData, width: number, lines: string[]): void {
  const b = data.business;
  lines.push(center((b.name.trim() || 'Barber Pro').toUpperCase(), width));
  if (b.address.trim()) b.address.trim().split(/\n+/).forEach((p) => lines.push(center(p, width)));
  const contact = [b.phone.trim() ? `Tel: ${b.phone.trim()}` : '', b.whatsapp.trim() && b.whatsapp.trim() !== b.phone.trim() ? `WhatsApp: ${b.whatsapp.trim()}` : '']
    .filter(Boolean)
    .join(' · ');
  if (contact) lines.push(center(contact, width));
  if (b.email.trim()) lines.push(center(b.email.trim(), width));
}

function footer(data: AppData, width: number, lines: string[]): void {
  const b = data.business;
  lines.push(rule(width));
  lines.push(center(b.name.trim() || 'Barber Pro', width));
  if (b.address.trim()) lines.push(center(b.address.trim(), width));
  const contact = [b.phone.trim() ? `Tel: ${b.phone.trim()}` : '', b.whatsapp.trim() && b.whatsapp.trim() !== b.phone.trim() ? `WhatsApp: ${b.whatsapp.trim()}` : '']
    .filter(Boolean)
    .join(' · ');
  if (contact) lines.push(center(contact, width));
}

export function buildSaleReceipt(data: AppData, sale: Sale): string {
  const width = widthFor(data.printer.widthMm);
  const lines: string[] = [];
  header(data, width, lines);
  lines.push(rule(width));
  lines.push(center('NOTA DE VENTA', width));
  lines.push(rule(width));
  lines.push(`Folio: ${sale.folio}`);
  const saleDate = new Date(sale.createdAt);
  const saleTime = `${String(saleDate.getHours()).padStart(2, '0')}:${String(saleDate.getMinutes()).padStart(2, '0')}`;
  lines.push(`Fecha: ${formatDateShort(todayISO(saleDate))}`);
  lines.push(`Hora: ${formatTime12(saleTime)}`);
  if (sale.clientName.trim()) lines.push(`Cliente: ${sale.clientName.trim()}`);
  if (sale.barberName.trim()) lines.push(`Barbero: ${sale.barberName.trim()}`);
  lines.push(`Concepto: ${sale.items.join(', ')}`);
  lines.push(`Metodo: ${sale.method}`);
  lines.push(rule(width));
  if ((sale.discount ?? 0) > 0) {
    lines.push(pair('Subtotal:', money(sale.subtotal, data.business.currency), width));
    lines.push(pair('Descuento:', `-${money(sale.discount ?? 0, data.business.currency)}`, width));
  }
  lines.push(pair('TOTAL A COBRAR:', money(sale.total, data.business.currency), width));
  if (sale.method === 'Efectivo') {
    lines.push(pair('Recibido:', money(sale.received ?? sale.total, data.business.currency), width));
    lines.push(pair('Cambio a dar:', money(sale.change ?? 0, data.business.currency), width));
  }
  lines.push(rule(width));
  lines.push(center('Gracias por su preferencia.', width));
  footer(data, width, lines);
  lines.push('');
  return lines.join('\n');
}

export function buildAppointmentReceipt(data: AppData, appt: Appointment): string {
  const width = widthFor(data.printer.widthMm);
  const lines: string[] = [];
  header(data, width, lines);
  lines.push(rule(width));
  lines.push(center('COMPROBANTE DE CITA', width));
  lines.push(rule(width));
  lines.push(`Folio: C-${appt.id.slice(-5).toUpperCase()}`);
  lines.push(`Fecha: ${formatDateShort(appt.date)}`);
  lines.push(`Hora: ${formatTime12(appt.startTime)}`);
  lines.push(`Cliente: ${appt.clientName}`);
  if (appt.barberName.trim()) lines.push(`Barbero: ${appt.barberName}`);
  lines.push(`Servicios: ${appt.serviceNames}`);
  lines.push(rule(width));
  lines.push(pair('TOTAL:', money(appt.price, data.business.currency), width));
  lines.push(rule(width));
  footer(data, width, lines);
  lines.push('');
  return lines.join('\n');
}

export function buildTestTicket(data: AppData): string {
  const width = widthFor(data.printer.widthMm);
  const lines: string[] = [];
  header(data, width, lines);
  lines.push(rule(width));
  lines.push(center('TICKET DE PRUEBA', width));
  lines.push(rule(width));
  lines.push('Impresora Bluetooth OK');
  lines.push(`Papel: ${data.printer.widthMm} mm ESC/POS`);
  lines.push('Acentos: áéíóú ñ ¿¡');
  footer(data, width, lines);
  lines.push('');
  return lines.join('\n');
}

function loadImage(src: string): Promise<HTMLImageElement | null> {
  return new Promise((resolve) => {
    if (!src) {
      resolve(null);
      return;
    }
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

/** Dibuja el ticket completo como imagen monocroma (raster ESC/POS). */
export async function renderTicketPng(text: string, widthMm: 58 | 80, logo?: string): Promise<string> {
  const width = widthMm === 80 ? 576 : 384;
  const ink = '#000000';
  const paper = '#ffffff';
  const lines = text.replace(/\n+$/, '').split('\n');
  const probe = document.createElement('canvas').getContext('2d');
  const fontSize = widthMm === 80 ? 30 : 20;
  const lineHeight = Math.round(fontSize * 1.35);
  let y = 12;
  let logoDraw: { img: HTMLImageElement; w: number; h: number } | null = null;
  const img = await loadImage(logo || '');
  if (img && img.width > 0 && img.height > 0) {
    const maxW = Math.round(width * 0.45);
    const maxH = 110;
    const scale = Math.min(maxW / img.width, maxH / img.height, 1);
    logoDraw = { img, w: Math.max(1, Math.round(img.width * scale)), h: Math.max(1, Math.round(img.height * scale)) };
  }
  const logoSpace = logoDraw ? logoDraw.h + 16 : 0;
  const height = Math.max(32, y + logoSpace + lines.length * lineHeight + 16);
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = Math.min(height, 16000);
  const ctx = canvas.getContext('2d');
  if (!ctx || !probe) return '';
  ctx.fillStyle = paper;
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  if (logoDraw) {
    ctx.drawImage(logoDraw.img, Math.round((width - logoDraw.w) / 2), y, logoDraw.w, logoDraw.h);
    y += logoSpace;
  }
  ctx.fillStyle = ink;
  ctx.textBaseline = 'top';
  ctx.font = `bold ${fontSize}px "Courier New", monospace`;
  for (const line of lines) {
    const textWidth = ctx.measureText(line).width;
    const baseFont = Math.max(6, Math.min(fontSize, fontSize * (width - 8) / Math.max(1, textWidth)));
    ctx.font = `bold ${baseFont}px "Courier New", monospace`;
    ctx.fillText(line, 4, y);
    y += lineHeight;
  }
  const dataUrl = canvas.toDataURL('image/png');
  return dataUrl.split(',')[1] ?? '';
}

export interface PrintResult {
  ok: boolean;
  simulated: boolean;
  message: string;
}

async function sendToPrinter(data: AppData, text: string): Promise<PrintResult> {
  if (!isNative()) {
    // En la vista previa web no hay Bluetooth: se simula la impresión.
    await new Promise((r) => setTimeout(r, 300));
    return { ok: true, simulated: true, message: 'Impresión simulada en vista previa web' };
  }
  if (!data.printer.address) {
    return { ok: false, simulated: false, message: 'Primero vincula una impresora en Más › Impresoras' };
  }
  try {
    await BarberNative.connectPrinter({ address: data.printer.address });
  } catch {
    // El plugin puede conservar la conexión; se intenta imprimir igual.
  }
  const printOnce = async () => {
    if (data.printer.method === 'TEXT') {
      await BarberNative.printText({ text, width: data.printer.widthMm });
    } else {
      const png = await renderTicketPng(text, data.printer.widthMm, data.business.logo);
      if (!png) throw new Error('No se pudo dibujar el ticket');
      await BarberNative.printBitmap({ imageBase64: png, widthMm: data.printer.widthMm });
    }
  };

  try {
    await printOnce();
    return { ok: true, simulated: false, message: 'Ticket enviado a la impresora' };
  } catch (err) {
    // Reintento por si la conexión estaba caída.
    try {
      await BarberNative.connectPrinter({ address: data.printer.address });
      await printOnce();
      return { ok: true, simulated: false, message: 'Ticket enviado a la impresora' };
    } catch {
      // Compatibilidad: si el modo con logo falla, se imprime solo texto sin logo.
      if (data.printer.method !== 'TEXT') {
        try {
          await BarberNative.printText({ text, width: data.printer.widthMm });
          return { ok: true, simulated: false, message: 'Ticket enviado sin logo (modo texto)' };
        } catch {
          // Sin respuesta de la impresora.
        }
      }
      const msg = err instanceof Error ? err.message : 'No se pudo imprimir';
      return { ok: false, simulated: false, message: msg };
    }
  }
}

export function printSaleReceipt(data: AppData, sale: Sale): Promise<PrintResult> {
  return sendToPrinter(data, buildSaleReceipt(data, sale));
}

export function printAppointmentReceipt(data: AppData, appt: Appointment): Promise<PrintResult> {
  return sendToPrinter(data, buildAppointmentReceipt(data, appt));
}

export function printTestTicket(data: AppData): Promise<PrintResult> {
  return sendToPrinter(data, buildTestTicket(data));
}

export async function scanPrinters(): Promise<{ name: string; address: string; bonded: boolean }[]> {
  if (!isNative()) return [];
  const res = await BarberNative.scanPrinters();
  return Array.isArray(res.devices) ? res.devices : [];
}

export async function connectPrinter(address: string): Promise<boolean> {
  if (!isNative()) return true;
  const res = await BarberNative.connectPrinter({ address });
  return !!res.connected;
}

export async function disconnectPrinter(): Promise<void> {
  if (!isNative()) return;
  try {
    await BarberNative.disconnectPrinter();
  } catch {
    // Sin conexión abierta.
  }
}
