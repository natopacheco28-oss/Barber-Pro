import {
  BarChart3,
  Bell,
  ChevronRight,
  Gift,
  Printer,
  Scissors,
  Settings,
  User,
  Wallet,
  Zap,
  type LucideIcon,
} from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { View } from '../lib/nav';
import { Card } from '../components/ui';
import { APP_VERSION } from '../lib/storage';

const OPTIONS: { view: View; label: string; hint: string; icon: LucideIcon; tone: string }[] = [
  { view: 'atencion', label: 'Atención rápida', hint: 'Cobro express y descuentos', icon: Zap, tone: 'bg-[#f0e9fe] text-[#6d3fc4]' },
  { view: 'servicios', label: 'Servicios', hint: 'Precios y duración', icon: Scissors, tone: 'bg-primarycontainer text-electric' },
  { view: 'barberos', label: 'Barberos', hint: 'Equipo y comisiones', icon: User, tone: 'bg-[#f8ecd3] text-[#a1741f]' },
  { view: 'caja', label: 'Caja', hint: 'Apertura, cierre y movimientos', icon: Wallet, tone: 'bg-[#e2f5ee] text-success' },
  { view: 'fidelidad', label: 'Fidelidad', hint: 'Puntos y recompensas', icon: Gift, tone: 'bg-[#f0e9fe] text-[#6d3fc4]' },
  { view: 'reportes', label: 'Reportes', hint: 'Ventas y rendimiento', icon: BarChart3, tone: 'bg-secondarycontainer text-[#0e5b52]' },
  { view: 'notificaciones', label: 'Notificaciones', hint: 'Campanita y recordatorios', icon: Bell, tone: 'bg-[#fdf0dd] text-[#a86a12]' },
  { view: 'impresoras', label: 'Impresoras', hint: 'Bluetooth, papel y prueba', icon: Printer, tone: 'bg-surfacevar text-deepblue' },
  { view: 'ajustes', label: 'Ajustes', hint: 'Negocio, respaldo y seguridad', icon: Settings, tone: 'bg-surfacevar text-ink' },
];

export function MoreScreen({ onOpen }: { onOpen: (view: View) => void }) {
  const { data } = useApp();
  const unread = data.notifications.filter((n) => !n.read).length;

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-base font-extrabold tracking-tight text-ink">Más</h2>
        <p className="text-xs text-muted">Todos los módulos de Barber Pro</p>
      </div>
      <div className="grid gap-2.5 sm:grid-cols-2">
        {OPTIONS.map((o) => (
          <Card key={o.view} onClick={() => onOpen(o.view)} className="flex items-center gap-3 p-3.5">
            <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${o.tone}`}>
              <o.icon className="h-5 w-5" />
            </span>
            <span className="min-w-0 flex-1">
              <span className="flex items-center gap-2">
                <span className="truncate text-sm font-bold text-ink">{o.label}</span>
                {o.view === 'notificaciones' && unread > 0 && (
                  <span className="rounded-full bg-electric px-1.5 py-0.5 text-[10px] font-bold text-white">{unread}</span>
                )}
              </span>
              <span className="mt-0.5 block truncate text-xs text-muted">{o.hint}</span>
            </span>
            <ChevronRight className="h-4 w-4 shrink-0 text-muted" />
          </Card>
        ))}
      </div>
      <p className="pb-1 text-center text-[11px] text-muted">Barber Pro V{APP_VERSION} · Capacitor</p>
    </div>
  );
}
