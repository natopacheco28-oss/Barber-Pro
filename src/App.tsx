import { useCallback, useEffect, useRef, useState } from 'react';
import { App as CapacitorApp } from '@capacitor/app';
import {
  Bell,
  CalendarDays,
  Home,
  Menu,
  ReceiptText,
  User,
  Users,
  type LucideIcon,
} from 'lucide-react';
import { Capacitor } from '@capacitor/core';
import appIcon from './assets/app-icon.png';
import { useApp } from './store/AppContext';
import type { View } from './lib/nav';
import { Button, EmptyState, Modal, Spinner, cn } from './components/ui';
import { LoginScreen } from './screens/LoginScreen';
import { DashboardScreen } from './screens/DashboardScreen';
import { AgendaScreen } from './screens/AgendaScreen';
import { PayScreen } from './screens/PayScreen';
import { QuickAttentionScreen } from './screens/QuickAttentionScreen';
import { ClientsScreen } from './screens/ClientsScreen';
import { MoreScreen } from './screens/MoreScreen';
import { ServicesScreen } from './screens/ServicesScreen';
import { BarbersScreen } from './screens/BarbersScreen';
import { CashierScreen } from './screens/CashierScreen';
import { LoyaltyScreen } from './screens/LoyaltyScreen';
import { ReportsScreen } from './screens/ReportsScreen';
import { NotificationsScreen } from './screens/NotificationsScreen';
import { PrinterScreen } from './screens/PrinterScreen';
import { SettingsScreen } from './screens/SettingsScreen';

type Tab = 'inicio' | 'agenda' | 'cobrar' | 'clientes' | 'mas';

const TABS: { value: Tab; label: string; icon: LucideIcon }[] = [
  { value: 'inicio', label: 'Inicio', icon: Home },
  { value: 'agenda', label: 'Agenda', icon: CalendarDays },
  { value: 'cobrar', label: 'Cobrar', icon: ReceiptText },
  { value: 'clientes', label: 'Clientes', icon: Users },
  { value: 'mas', label: 'Más', icon: Menu },
];

const SUB_VIEWS: View[] = ['atencion', 'servicios', 'barberos', 'caja', 'fidelidad', 'reportes', 'notificaciones', 'impresoras', 'ajustes'];

const TITLES: Record<View, string> = {
  inicio: 'Resumen general',
  agenda: 'Agenda y citas',
  cobrar: 'Cobrar e imprimir',
  atencion: 'Atención rápida',
  clientes: 'Directorio de clientes',
  mas: 'Todos los módulos',
  servicios: 'Servicios',
  barberos: 'Barberos',
  caja: 'Caja',
  fidelidad: 'Fidelidad',
  reportes: 'Reportes',
  notificaciones: 'Notificaciones',
  impresoras: 'Impresoras',
  ajustes: 'Configuración',
};

export default function App() {
  const { loaded, sessionChecked, user } = useApp();

  if (!loaded || !sessionChecked) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-lightbg">
        <div className="flex h-16 w-16 items-center justify-center rounded-3xl bg-gradient-to-br from-electric to-turquoise text-3xl font-black text-white shadow-fab">
          B
        </div>
        <div className="flex items-center gap-2 text-sm font-medium text-muted">
          <Spinner className="h-4 w-4 text-electric" /> Cargando Barber Pro…
        </div>
      </div>
    );
  }

  if (!user) return <LoginScreen />;
  return <MainShell />;
}

function MainShell() {
  const { data, user, toasts, dismissToast } = useApp();
  const [view, setView] = useState<View>('inicio');
  const [exitOpen, setExitOpen] = useState(false);

  const navigate = useCallback((next: View) => {
    setView(next);
    window.scrollTo({ top: 0 });
  }, []);

  // Botón atrás del teléfono: primero vuelve al inicio; en el inicio pide confirmar la salida.
  const viewRef = useRef(view);
  viewRef.current = view;
  useEffect(() => {
    if (!Capacitor.isNativePlatform()) return;
    let handle: { remove: () => Promise<void> } | undefined;
    let disposed = false;
    void CapacitorApp.addListener('backButton', () => {
      if (viewRef.current !== 'inicio') {
        setView('inicio');
        setExitOpen(false);
        window.scrollTo({ top: 0 });
      } else {
        setExitOpen(true);
      }
    }).then((h) => {
      if (disposed) void h.remove();
      else handle = h;
    });
    return () => {
      disposed = true;
      void handle?.remove();
    };
  }, []);

  useEffect(() => {
    const name = data.business.name.trim() || 'Barber Pro';
    document.title = name.toLowerCase() === 'barber pro' ? 'Barber Pro' : `${name} · Barber Pro`;
  }, [data.business.name]);

  const activeTab: Tab = SUB_VIEWS.includes(view) ? 'mas' : (view as Tab);
  const unread = data.notifications.filter((n) => !n.read).length;

  return (
    <div className="min-h-screen bg-lightbg">
      <header className="safe-top sticky top-0 z-30 border-b border-outline/50 bg-lightbg/90 backdrop-blur">
        <div className="mx-auto flex max-w-3xl items-center justify-between gap-3 px-4 py-3">
          <button onClick={() => navigate('inicio')} className="flex min-w-0 items-center gap-2.5 text-left">
            <img
              src={appIcon}
              alt="Barber Pro"
              className="h-9 w-9 shrink-0 rounded-xl object-cover shadow-sm"
            />
            <span className="min-w-0 leading-tight">
              <span className="block truncate text-sm font-extrabold tracking-tight text-ink">
                {data.business.name.trim() || 'Barber Pro'}
              </span>
              <span className="block truncate text-[11px] text-muted">{TITLES[view]}</span>
            </span>
          </button>

          <div className="flex shrink-0 items-center gap-1.5">
            <button
              aria-label={`Notificaciones${unread ? `, ${unread} sin leer` : ''}`}
              onClick={() => navigate('notificaciones')}
              className="relative flex h-10 w-10 items-center justify-center rounded-xl bg-white text-ink shadow-sm transition-[transform,background-color] duration-150 ease-out active:scale-95"
            >
              <Bell className="h-5 w-5" />
              {unread > 0 && (
                <span className="absolute -right-1 -top-1 flex h-5 min-w-[20px] items-center justify-center rounded-full bg-danger px-1 text-[10px] font-bold text-white">
                  {unread > 99 ? '99+' : unread}
                </span>
              )}
            </button>
            <span className="flex max-w-[110px] items-center gap-1.5 rounded-full border border-outline bg-white px-2.5 py-1.5 text-xs font-semibold text-ink">
              <User className="h-3.5 w-3.5 shrink-0 text-electric" />
              <span className="truncate">{user}</span>
            </span>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl px-4 pb-nav pt-4">
        {view === 'inicio' && <DashboardScreen onOpen={navigate} />}
        {view === 'agenda' && <AgendaScreen />}
        {view === 'cobrar' && <PayScreen />}
        {view === 'atencion' && <QuickAttentionScreen />}
        {view === 'clientes' && <ClientsScreen />}
        {view === 'mas' && <MoreScreen onOpen={navigate} />}
        {view === 'servicios' && <ServicesScreen />}
        {view === 'barberos' && <BarbersScreen />}
        {view === 'caja' && <CashierScreen />}
        {view === 'fidelidad' && <LoyaltyScreen />}
        {view === 'reportes' && <ReportsScreen />}
        {view === 'notificaciones' && <NotificationsScreen />}
        {view === 'impresoras' && <PrinterScreen />}
        {view === 'ajustes' && <SettingsScreen onOpen={navigate} />}
        {!TITLES[view] && <EmptyState text="Módulo no encontrado." />}
      </main>

      <nav className="safe-bottom fixed inset-x-0 bottom-0 z-30 border-t border-outline/70 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-3xl items-stretch justify-around px-1 pb-1 pt-1.5">
          {TABS.map((t) => {
            const active = activeTab === t.value;
            const Icon = t.icon;
            return (
              <button
                key={t.value}
                onClick={() => navigate(t.value)}
                aria-current={active ? 'page' : undefined}
                className={cn(
                  'relative flex min-w-0 flex-1 flex-col items-center gap-0.5 rounded-xl px-1 py-1.5 text-[11px] font-semibold transition-[transform,color] duration-150 ease-out active:scale-95',
                  active ? 'text-electric' : 'text-muted hover:text-ink',
                )}
              >
                <span className={cn('flex h-7 w-11 items-center justify-center rounded-full', active && 'bg-primarycontainer')}>
                  <Icon className="h-[18px] w-[18px]" strokeWidth={active ? 2.4 : 2} />
                </span>
                {t.label}
              </button>
            );
          })}
        </div>
      </nav>

      <Modal
        open={exitOpen}
        title="Salir"
        onClose={() => setExitOpen(false)}
        footer={
          <>
            <Button variant="ghost" onClick={() => setExitOpen(false)}>Cancelar</Button>
            <Button variant="danger" onClick={() => { setExitOpen(false); void CapacitorApp.exitApp(); }}>
              Salir
            </Button>
          </>
        }
      >
        <p className="text-sm text-muted">¿Deseas salir de Barber Pro?</p>
      </Modal>

      <div className="pointer-events-none fixed inset-x-0 bottom-20 z-40 flex flex-col items-center gap-2 px-4">
        {toasts.map((t) => (
          <button
            key={t.id}
            onClick={() => dismissToast(t.id)}
            className={cn(
              'pointer-events-auto max-w-sm animate-toast-in rounded-2xl px-4 py-3 text-left text-sm font-semibold shadow-lg',
              t.tone === 'error'
                ? 'bg-[#b03a42] text-white'
                : t.tone === 'info'
                  ? 'bg-deepblue text-white'
                  : 'bg-graphite text-white',
            )}
          >
            {t.message}
          </button>
        ))}
      </div>
    </div>
  );
}
