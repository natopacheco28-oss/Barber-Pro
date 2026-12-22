import {
  CalendarPlus,
  ChevronRight,
  Clock,
  DollarSign,
  MapPin,
  Phone,
  Scissors,
  Trash2,
  UserPlus,
  Users,
  Zap,
} from 'lucide-react';
import { useState } from 'react';
import { useApp } from '../store/AppContext';
import type { Appointment } from '../lib/types';
import type { View } from '../lib/nav';
import { Badge, Button, Card, EmptyState, Modal, SectionTitle } from '../components/ui';
import { formatDateLong, formatTime12, money, startOfDay, todayISO } from '../lib/format';

const statusTone = {
  PENDING: 'warning',
  CONFIRMED: 'info',
  FINISHED: 'neutral',
  CANCELED: 'danger',
} as const;

const statusLabel = {
  PENDING: 'Pendiente',
  CONFIRMED: 'Confirmado',
  FINISHED: 'Finalizado',
  CANCELED: 'Cancelado',
} as const;

export function DashboardScreen({ onOpen }: { onOpen: (view: View) => void }) {
  const { data, deleteAppointment, toast } = useApp();
  const [toDelete, setToDelete] = useState<Appointment | null>(null);
  const today = todayISO();
  const todayAppts = data.appointments
    .filter((a) => a.date === today && a.status !== 'CANCELED')
    .sort((a, b) => a.startTime.localeCompare(b.startTime));
  const dayStart = startOfDay(Date.now());
  const todaySales = data.sales.filter((s) => s.createdAt >= dayStart);
  const todayTotal = todaySales.reduce((sum, s) => sum + s.total, 0);
  const currency = data.business.currency;
  const nextAppts = todayAppts.filter((a) => a.status !== 'FINISHED').slice(0, 4);

  const actions: { label: string; hint: string; icon: typeof CalendarPlus; view: View; tone: string }[] = [
    { label: 'Atención rápida', hint: 'Cobro express con descuento', icon: Zap, view: 'atencion', tone: 'bg-[#f0e9fe] text-[#6d3fc4]' },
    { label: 'Nueva cita', hint: 'Agenda y WhatsApp', icon: CalendarPlus, view: 'agenda', tone: 'bg-primarycontainer text-electric' },
    { label: 'Cobrar', hint: 'Nota impresa al instante', icon: DollarSign, view: 'cobrar', tone: 'bg-[#e2f5ee] text-success' },
    { label: 'Clientes', hint: 'Directorio y puntos', icon: UserPlus, view: 'clientes', tone: 'bg-[#f8ecd3] text-[#a1741f]' },
    { label: 'Caja', hint: 'Apertura y cierre', icon: Scissors, view: 'caja', tone: 'bg-secondarycontainer text-[#0e5b52]' },
  ];

  return (
    <div className="space-y-5">
      <div className="overflow-hidden rounded-3xl bg-gradient-to-br from-deepblue via-[#2f4d7d] to-electric p-5 text-white shadow-fab">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="text-xs font-semibold uppercase tracking-wider text-white/70">Hoy · {formatDateLong(today)}</p>
            <h1 className="mt-1 truncate text-2xl font-extrabold tracking-tight">
              {data.business.name.trim() || 'Barber Pro'}
            </h1>
            <p className="mt-1 flex items-center gap-1.5 text-sm text-white/80">
              <Clock className="h-4 w-4 shrink-0" />
              {formatTime12(data.business.openTime)} – {formatTime12(data.business.closeTime)}
            </p>
          </div>
          <div className="flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-2xl bg-white/90 p-1 shadow-sm backdrop-blur">
            {data.business.logo ? (
              <img src={data.business.logo} alt="Logo del negocio" className="h-full w-full object-contain" />
            ) : (
              <span className="text-xl font-black text-deepblue">
                {(data.business.name.trim() || 'B').charAt(0).toUpperCase()}
              </span>
            )}
          </div>
        </div>
        <div className="mt-5 grid grid-cols-3 gap-2">
          <div className="rounded-2xl bg-white/12 px-3 py-3 backdrop-blur-sm">
            <p className="text-[11px] font-semibold uppercase tracking-wide text-white/70">Citas</p>
            <p className="mt-0.5 text-xl font-extrabold">{todayAppts.length}</p>
          </div>
          <div className="rounded-2xl bg-white/12 px-3 py-3 backdrop-blur-sm">
            <p className="text-[11px] font-semibold uppercase tracking-wide text-white/70">Ventas</p>
            <p className="mt-0.5 truncate text-xl font-extrabold">{money(todayTotal, currency)}</p>
          </div>
          <div className="rounded-2xl bg-white/12 px-3 py-3 backdrop-blur-sm">
            <p className="text-[11px] font-semibold uppercase tracking-wide text-white/70">Clientes</p>
            <p className="mt-0.5 text-xl font-extrabold">{data.clients.length}</p>
          </div>
        </div>
      </div>

      <div>
        <SectionTitle title="Acciones rápidas" />
        <div className="grid grid-cols-2 gap-3">
          {actions.map((a) => (
            <button
              key={a.label}
              onClick={() => onOpen(a.view)}
              className="flex items-start gap-3 rounded-2xl border border-outline/60 bg-white p-4 text-left shadow-card transition-[transform,box-shadow] duration-150 ease-out hover:shadow-md active:scale-[0.97]"
            >
              <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${a.tone}`}>
                <a.icon className="h-5 w-5" />
              </span>
              <span className="min-w-0">
                <span className="block truncate text-sm font-bold text-ink">{a.label}</span>
                <span className="mt-0.5 block text-xs leading-snug text-muted">{a.hint}</span>
              </span>
            </button>
          ))}
        </div>
      </div>

      <div>
        <SectionTitle
          title="Próximas citas de hoy"
          action={
            <Button size="sm" variant="ghost" onClick={() => onOpen('agenda')} icon={<ChevronRight className="h-4 w-4" />}>
              Agenda
            </Button>
          }
        />
        {nextAppts.length === 0 ? (
          <EmptyState
            text="No hay más citas pendientes para hoy."
            icon={CalendarPlus}
            action={
              <Button size="sm" variant="outline" onClick={() => onOpen('agenda')}>
                Agendar cita
              </Button>
            }
          />
        ) : (
          <div className="space-y-2.5">
            {nextAppts.map((a) => (
              <Card key={a.id} className="flex items-center gap-3 p-3.5">
                <div className="w-16 shrink-0 rounded-xl bg-primarycontainer px-2 py-1.5 text-center">
                  <p className="text-sm font-extrabold leading-tight text-deepblue">{formatTime12(a.startTime)}</p>
                </div>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-bold text-ink">{a.clientName || 'Cliente'}</p>
                  <p className="mt-0.5 truncate text-xs text-muted">
                    {a.serviceNames}
                    {a.barberName ? ` · ${a.barberName}` : ''}
                  </p>
                </div>
                <div className="flex shrink-0 flex-col items-end gap-1">
                  <Badge tone={statusTone[a.status]}>{statusLabel[a.status]}</Badge>
                  <span className="text-xs font-bold text-ink">{money(a.price, currency)}</span>
                </div>
                <button
                  type="button"
                  aria-label={`Eliminar la cita de ${a.clientName || 'cliente'}`}
                  onClick={() => setToDelete(a)}
                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-danger transition-[transform,background-color] duration-150 ease-out hover:bg-[#fbe3e5] active:scale-95"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </Card>
            ))}
          </div>
        )}
      </div>

      <div className="grid grid-cols-2 gap-3">
        <Card className="p-3.5">
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted">
            <Users className="h-3.5 w-3.5" /> Clientes activos
          </p>
          <p className="mt-1 text-2xl font-extrabold text-ink">{data.clients.length}</p>
        </Card>
        <Card className="p-3.5">
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted">
            <Phone className="h-3.5 w-3.5" /> Recordatorios
          </p>
          <p className="mt-1 text-2xl font-extrabold text-ink">{data.notificationPrefs.minutesBefore} min</p>
          <p className="mt-0.5 truncate text-[11px] text-muted">Antes de cada cita</p>
        </Card>
      </div>

      {data.business.address.trim() && (
        <p className="flex items-center justify-center gap-1.5 pb-1 text-xs text-muted">
          <MapPin className="h-3.5 w-3.5" /> {data.business.address.trim()}
        </p>
      )}

      <Modal
        open={!!toDelete}
        title="Eliminar cita"
        onClose={() => setToDelete(null)}
        footer={
          <>
            <Button variant="ghost" onClick={() => setToDelete(null)}>Cancelar</Button>
            <Button
              variant="danger"
              onClick={() => {
                if (toDelete) deleteAppointment(toDelete.id);
                setToDelete(null);
                toast('Cita eliminada');
              }}
            >
              Eliminar
            </Button>
          </>
        }
      >
        <p className="text-sm text-muted">
          Se eliminará la cita de <span className="font-bold text-ink">{toDelete?.clientName}</span> a las {toDelete ? formatTime12(toDelete.startTime) : ''}. Esta acción no se puede deshacer.
        </p>
      </Modal>
    </div>
  );
}
