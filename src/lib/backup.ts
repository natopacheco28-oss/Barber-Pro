import { Capacitor, registerPlugin } from '@capacitor/core';
import { Directory, Encoding, Filesystem } from '@capacitor/filesystem';
import { Share } from '@capacitor/share';
import type { AppData } from './types';
import { normalizeData, createDefaultData } from './storage';
import { uid } from './format';

interface BarberNativePlugin {
  saveTextFile(options: { content: string; fileName: string; mimeType: string }): Promise<{ saved: boolean; uri: string }>;
  readSqliteTables(options: { base64: string }): Promise<{ tables: string }>;
  readBackupZip(options: { base64: string }): Promise<{ tables: string; username?: string; passHash?: string; printerName?: string; printerAddress?: string; paperWidthMm?: number }>;
}

const BarberNative = registerPlugin<BarberNativePlugin>('BarberNative');

export function backupFileName(): string {
  const now = new Date();
  const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}-${String(now.getHours()).padStart(2, '0')}${String(now.getMinutes()).padStart(2, '0')}`;
  return `barberpro-respaldo-${stamp}.json`;
}

/** Exporta todos los datos, ajustes y credenciales de acceso. */
export async function exportBackup(data: AppData): Promise<string> {
  const fileName = backupFileName();
  const content = JSON.stringify({ app: 'BarberPro', version: 1, exportedAt: Date.now(), data }, null, 2);
  if (Capacitor.isNativePlatform()) {
    try {
      const res = await BarberNative.saveTextFile({ content, fileName, mimeType: 'application/json' });
      if (res?.saved) return `Respaldo guardado: ${fileName}`;
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      if (/cancel/i.test(msg)) return 'Guardado cancelado';
    }
    try {
      const res = await Filesystem.writeFile({
        path: fileName,
        data: content,
        directory: Directory.Cache,
        encoding: Encoding.UTF8,
      });
      await Share.share({ title: 'Respaldo de Barber Pro', url: res.uri, dialogTitle: 'Guardar respaldo' });
      return `Respaldo listo: ${fileName}`;
    } catch {
      // Si falla el complemento, intenta la descarga web.
    }
  }
  const blob = new Blob([content], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
  return `Respaldo guardado: ${fileName}`;
}

function fileToBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('No se pudo leer el archivo'));
    reader.onload = () => {
      const res = typeof reader.result === 'string' ? reader.result : '';
      const idx = res.indexOf(',');
      resolve(idx >= 0 ? res.slice(idx + 1) : res);
    };
    reader.readAsDataURL(file);
  });
}

function asBool(v: unknown): boolean {
  return v === 1 || v === true || v === '1';
}

function mapLegacyTables(tables: Record<string, any[]>): AppData {
  const base = createDefaultData();
  const businessRows = Array.isArray(tables.business) ? tables.business : [];
  const b = (businessRows[0] ?? {}) as Record<string, any>;
  const clientsRaw = Array.isArray(tables.clients) ? tables.clients : [];
  const servicesRaw = Array.isArray(tables.services) ? tables.services : [];
  const barbersRaw = Array.isArray(tables.barbers) ? tables.barbers : [];
  const appointmentsRaw = Array.isArray(tables.appointments) ? tables.appointments : [];
  const salesRaw = Array.isArray(tables.sales) ? tables.sales : [];
  const registersRaw = Array.isArray(tables.cash_registers) ? tables.cash_registers : [];
  const movementsRaw = Array.isArray(tables.cash_movements) ? tables.cash_movements : [];
  const rewardsRaw = Array.isArray(tables.rewards) ? tables.rewards : [];
  const loyaltyRulesRaw = Array.isArray(tables.loyalty_rules) ? tables.loyalty_rules : [];
  const notificationsRaw = Array.isArray(tables.notifications) ? tables.notifications : [];

  const clients = clientsRaw.map((c) => ({
    id: String(c.id ?? uid()),
    fullName: String(c.fullName ?? ''),
    phone: String(c.phone ?? ''),
    preferences: String(c.preferences ?? ''),
    notes: String(c.notes ?? ''),
    totalSpent: Number(c.totalSpent) || 0,
    visits: Number(c.visits) || 0,
    points: Number(c.points) || 0,
    createdAt: Number(c.registeredAt) || Date.now(),
  }));
  const clientMap = new Map(clients.map((c) => [c.id, c]));

  const services = servicesRaw.map((s) => ({
    id: String(s.id ?? uid()),
    name: String(s.name ?? ''),
    description: String(s.description ?? ''),
    price: Number(s.price) || 0,
    durationMinutes: Number(s.durationMinutes) || 30,
    category: String(s.category ?? 'General'),
    isActive: asBool(s.isActive),
  }));
  const serviceMap = new Map(services.map((s) => [s.id, s]));

  const barbers = barbersRaw.map((ba) => ({
    id: String(ba.id ?? uid()),
    name: String(ba.name ?? ''),
    phone: String(ba.phone ?? ''),
    specialties: String(ba.specialties ?? ''),
    isActive: asBool(ba.isActive),
    commissionType: 'PERCENT' as const,
    commissionValue: 40,
  }));
  const barberMap = new Map(barbers.map((ba) => [ba.id, ba]));

  const appointments = appointmentsRaw.map((a) => {
    const serviceIds = String(a.serviceIds ?? '')
      .split(',')
      .map((x) => x.trim())
      .filter(Boolean);
    const client = clientMap.get(String(a.clientId));
    const barber = a.barberId != null ? barberMap.get(String(a.barberId)) : undefined;
    return {
      id: String(a.id ?? uid()),
      clientId: String(a.clientId ?? ''),
      clientName: client?.fullName ?? '',
      clientPhone: client?.phone ?? '',
      barberId: a.barberId != null ? String(a.barberId) : null,
      barberName: barber?.name ?? '',
      serviceIds,
      serviceNames:
        serviceIds.map((id) => serviceMap.get(id)?.name ?? '').filter(Boolean).join(', ') ||
        String(a.serviceIds ?? ''),
      date: String(a.date ?? ''),
      startTime: String(a.startTime ?? ''),
      durationMinutes: Number(a.durationMinutes) || 30,
      price: Number(a.price) || 0,
      status: (a.status ?? 'PENDING') as AppData['appointments'][number]['status'],
      observations: String(a.observations ?? ''),
      createdAt: Number(a.createdAt) || Date.now(),
    };
  });

  const sales = salesRaw.map((s) => {
    const itemsStr = String(s.items ?? '');
    const client = s.clientId != null ? clientMap.get(String(s.clientId)) : undefined;
    const barber = s.barberId != null ? barberMap.get(String(s.barberId)) : undefined;
    const pm = String(s.paymentMethods ?? '');
    const firstMethod = pm.split(',')[0]?.split(':')[0]?.trim().toUpperCase() ?? 'CASH';
    const method =
      firstMethod === 'CARD' ? 'Tarjeta' : firstMethod === 'TRANSFER' ? 'Transferencia' : 'Efectivo';
    return {
      id: String(s.id ?? uid()),
      folio: String(s.folio ?? ''),
      clientId: s.clientId != null ? String(s.clientId) : null,
      clientName: client?.fullName ?? '',
      barberId: s.barberId != null ? String(s.barberId) : null,
      barberName: barber?.name ?? '',
      items: itemsStr ? [itemsStr] : [],
      subtotal: Number(s.subtotal) || 0,
      total: Number(s.total) || 0,
      method,
      received: method === 'Efectivo' ? Number(s.total) || 0 : undefined,
      change: 0,
      pointsEarned: Number(s.pointsEarned) || 0,
      createdAt: Number(s.createdAt) || Date.now(),
    };
  });

  const movementsByRegister = new Map<string, any[]>();
  for (const m of movementsRaw) {
    const key = String(m.registerId);
    if (!movementsByRegister.has(key)) movementsByRegister.set(key, []);
    movementsByRegister.get(key)!.push(m);
  }
  const registers = registersRaw.map((r) => ({
    id: String(r.id ?? uid()),
    openedAt: Number(r.openedAt) || Date.now(),
    closedAt: r.closedAt != null ? Number(r.closedAt) : undefined,
    openingAmount: Number(r.openingAmount) || 0,
    closingAmount: r.closingAmount != null ? Number(r.closingAmount) : undefined,
    expectedAmount: r.expectedAmount != null ? Number(r.expectedAmount) : undefined,
    difference: r.difference != null ? Number(r.difference) : undefined,
    status: (r.status ?? 'OPEN') as 'OPEN' | 'CLOSED',
    movements: (movementsByRegister.get(String(r.id)) || []).map((m) => ({
      id: String(m.id ?? uid()),
      type: (m.type === 'REFUND' ? 'OUT' : (m.type ?? 'IN')) as 'IN' | 'OUT' | 'SALE',
      amount: Number(m.amount) || 0,
      description: String(m.description ?? ''),
      createdAt: Number(m.createdAt) || Date.now(),
    })),
  }));

  const rewards = rewardsRaw.map((r) => ({
    id: String(r.id ?? uid()),
    name: String(r.name ?? ''),
    pointsRequired: Number(r.pointsRequired) || 0,
    visitsRequired: Number(r.visitsRequired) || 0,
    isActive: asBool(r.isActive),
  }));

  const loyaltyRule = loyaltyRulesRaw[0] as Record<string, any> | undefined;
  const loyalty = loyaltyRule
    ? {
        pointsPerVisit: Number(loyaltyRule.pointsPerVisit) || base.loyalty.pointsPerVisit,
        pointsPerPeso: Number(loyaltyRule.pointsPerPeso) || base.loyalty.pointsPerPeso,
        pointValue: Number(loyaltyRule.pointValue) || base.loyalty.pointValue,
        minRedeem: Number(loyaltyRule.minRedeemPoints) || base.loyalty.minRedeem,
      }
    : base.loyalty;

  const notifications = notificationsRaw.map((n) => ({
    id: String(n.id ?? uid()),
    type: (['APPOINTMENT', 'REMINDER', 'WHATSAPP', 'SYSTEM', 'SALE'].includes(String(n.type))
      ? (n.type as any)
      : 'SYSTEM') as AppData['notifications'][number]['type'],
    title: String(n.title ?? ''),
    body: String(n.body ?? ''),
    createdAt: Number(n.createdAt) || Date.now(),
    read: asBool(n.read),
  }));

  const business = {
    ...base.business,
    name: String(b.name ?? base.business.name),
    address: String(b.address ?? ''),
    phone: String(b.phone ?? ''),
    whatsapp: String(b.whatsapp ?? ''),
    email: String(b.email ?? ''),
    currency: String(b.currency ?? 'MXN'),
    taxRate: Number(b.taxRate) || 0,
    defaultDuration: Number(b.defaultAppointmentDuration) || 30,
    openTime: String(b.openTime ?? '09:00'),
    closeTime: String(b.closeTime ?? '20:00'),
    workingDays: String(b.workingDays ?? '1,2,3,4,5,6'),
    loyaltyEnabled: asBool(b.loyaltyEnabled),
    logo: '',
  };

  return {
    schema: 1,
    auth: base.auth,
    business,
    clients,
    services: services.length ? services : base.services,
    barbers: barbers.length ? barbers : base.barbers,
    appointments,
    sales,
    registers,
    notifications,
    rewards: rewards.length ? rewards : base.rewards,
    loyalty,
    printer: base.printer,
    notificationPrefs: base.notificationPrefs,
    folioCount: sales.length,
  };
}

async function readLegacySqliteBackup(file: File): Promise<AppData> {
  if (!Capacitor.isNativePlatform()) {
    throw new Error('Restaurar copias de la versión anterior solo está disponible en la app Android');
  }
  const base64 = await fileToBase64(file);
  const res = await BarberNative.readSqliteTables({ base64 });
  const tables = typeof res.tables === 'string' ? JSON.parse(res.tables) : res.tables;
  const mapped = mapLegacyTables(tables as Record<string, any[]>);
  const normalized = normalizeData(mapped);
  if (!normalized) throw new Error('No se pudo convertir el respaldo');
  return normalized;
}

async function readLegacyZipBackup(file: File): Promise<AppData> {
  if (!Capacitor.isNativePlatform()) {
    throw new Error('Restaurar copias de la versión anterior solo está disponible en la app Android');
  }
  const base64 = await fileToBase64(file);
  const res = await BarberNative.readBackupZip({ base64 });
  const tables = typeof res.tables === 'string' ? JSON.parse(res.tables) : res.tables;
  const mapped = mapLegacyTables(tables as Record<string, any[]>);
  if (res.username) mapped.auth.username = String(res.username);
  if (res.passHash) {
    mapped.auth.passwordHash = String(res.passHash);
    mapped.auth.masterHash = String(res.passHash);
  }
  if (res.printerName || res.printerAddress || res.paperWidthMm) {
    mapped.printer = {
      ...mapped.printer,
      ...(res.printerName ? { name: String(res.printerName) } : {}),
      ...(res.printerAddress ? { address: String(res.printerAddress) } : {}),
      ...(res.paperWidthMm ? { widthMm: (res.paperWidthMm === 80 ? 80 : 58) as 58 | 80 } : {}),
    };
  }
  const normalized = normalizeData(mapped);
  if (!normalized) throw new Error('No se pudo convertir el respaldo');
  return normalized;
}

export async function readBackupFile(file: File): Promise<AppData> {
  const name = file.name.toLowerCase();
  if (name.endsWith('.zip')) {
    return readLegacyZipBackup(file);
  }
  if (name.endsWith('.db') || name.endsWith('.sqlite') || name.endsWith('.sqlite3')) {
    return readLegacySqliteBackup(file);
  }
  const text = await file.text();
  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch {
    throw new Error('El archivo no es un respaldo válido');
  }
  const obj = parsed as { data?: unknown };
  const restored = normalizeData(obj && typeof obj === 'object' && 'data' in obj ? obj.data : parsed);
  if (!restored) throw new Error('El archivo no tiene datos de Barber Pro');
  return restored;
}
