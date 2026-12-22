export type ID = string;

export interface Auth {
  username: string;
  passwordHash: string;
  masterHash: string;
}

export interface Business {
  name: string;
  address: string;
  phone: string;
  whatsapp: string;
  email: string;
  logo: string;
  currency: string;
  taxRate: number;
  defaultDuration: number;
  openTime: string;
  closeTime: string;
  lunchBreakEnabled: boolean;
  lunchStartTime: string;
  lunchEndTime: string;
  workingDays: string;
  loyaltyEnabled: boolean;
}

export interface Client {
  id: ID;
  fullName: string;
  phone: string;
  preferences: string;
  notes: string;
  visits: number;
  totalSpent: number;
  points: number;
  createdAt: number;
}

export interface Service {
  id: ID;
  name: string;
  description: string;
  price: number;
  durationMinutes: number;
  category: string;
  isActive: boolean;
}

export interface Barber {
  id: ID;
  name: string;
  phone: string;
  specialties: string;
  isActive: boolean;
  commissionType: 'PERCENT' | 'FIXED';
  commissionValue: number;
}

export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'FINISHED' | 'CANCELED';

export interface Appointment {
  id: ID;
  clientId: ID | null;
  clientName: string;
  clientPhone: string;
  barberId: ID | null;
  barberName: string;
  serviceIds: ID[];
  serviceNames: string;
  date: string;
  startTime: string;
  durationMinutes: number;
  price: number;
  status: AppointmentStatus;
  observations: string;
  createdAt: number;
}

export interface Sale {
  id: ID;
  folio: string;
  clientId: ID | null;
  clientName: string;
  barberId: ID | null;
  barberName: string;
  items: string[];
  subtotal: number;
  /** Descuento aplicado en dinero (subtotal - descuento = total). */
  discount?: number;
  total: number;
  method: string;
  received?: number;
  change?: number;
  pointsEarned: number;
  createdAt: number;
}

export interface CashMovement {
  id: ID;
  type: 'IN' | 'OUT' | 'SALE';
  amount: number;
  description: string;
  createdAt: number;
  saleId?: ID;
}

export interface CashRegister {
  id: ID;
  openedAt: number;
  closedAt?: number;
  openingAmount: number;
  closingAmount?: number;
  status: 'OPEN' | 'CLOSED';
  movements: CashMovement[];
}

export interface AppNotification {
  id: ID;
  type: 'APPOINTMENT' | 'REMINDER' | 'WHATSAPP' | 'SYSTEM' | 'SALE';
  title: string;
  body: string;
  createdAt: number;
  read: boolean;
  key?: string;
  appointmentId?: ID;
}

export interface Reward {
  id: ID;
  name: string;
  pointsRequired: number;
  visitsRequired: number;
  isActive: boolean;
}

export interface LoyaltyRule {
  pointsPerVisit: number;
  pointsPerPeso: number;
  pointValue: number;
  minRedeem: number;
}

export interface PrinterSettings {
  address: string;
  name: string;
  widthMm: 58 | 80;
  method: 'AUTO' | 'TEXT';
}

export interface AppData {
  schema: number;
  auth: Auth;
  business: Business;
  clients: Client[];
  services: Service[];
  barbers: Barber[];
  appointments: Appointment[];
  sales: Sale[];
  registers: CashRegister[];
  notifications: AppNotification[];
  rewards: Reward[];
  loyalty: LoyaltyRule;
  printer: PrinterSettings;
  notificationPrefs: { enabled: boolean; minutesBefore: number };
  folioCount: number;
}
