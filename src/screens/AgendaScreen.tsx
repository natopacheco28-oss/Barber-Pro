import { useMemo, useState } from 'react';
import {
  CalendarDays,
  CalendarPlus,
  Check,
  ChevronLeft,
  ChevronRight,
  MessageCircle,
  Printer,
  Search,
  Trash2,
  User,
  X,
} from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Appointment, AppointmentStatus } from '../lib/types';
import { Badge, Button, Card, EmptyState, Field, Input, Modal, SectionTitle, Textarea, cn } from '../components/ui';
import { addDaysISO, formatDateLong, formatTime12, money, parseTimeInput, todayISO } from '../lib/format';
import { appointmentConfirmation, appointmentReminder, openWhatsApp } from '../lib/whatsapp';
import { printAppointmentReceipt } from '../lib/printer';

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

const STATUSES: AppointmentStatus[] = ['PENDING', 'CONFIRMED', 'FINISHED', 'CANCELED'];

export function AgendaScreen() {
  const { data, toast, setAppointmentStatus, deleteAppointment, pushNotification } = useApp();
  const [date, setDate] = useState(todayISO());
  const [showForm, setShowForm] = useState(false);
  const [toDelete, setToDelete] = useState<Appointment | null>(null);
  const [printingId, setPrintingId] = useState<string | null>(null);

  const appts = useMemo(
    () =>
      data.appointments
        .filter((a) => a.date === date)
        .sort((a, b) => a.startTime.localeCompare(b.startTime)),
    [data.appointments, date],
  );

  async function sendReminder(appt: Appointment) {
    if (!appt.clientPhone.trim()) {
      toast('El cliente no tiene teléfono registrado', 'error');
      return;
    }
    const message = appointmentReminder(appt, data.business);
    const ok = await openWhatsApp(appt.clientPhone, message);
    if (ok) {
      pushNotification('WHATSAPP', 'Recordatorio preparado', `${appt.clientName} · ${appt.serviceNames}`);
      toast('Mensaje listo en WhatsApp. Presiona enviar.');
    } else {
      toast('No se pudo abrir WhatsApp', 'error');
    }
  }

  async function reprint(appt: Appointment) {
    if (printingId) return;
    setPrintingId(appt.id);
    try {
      const res = await printAppointmentReceipt(data, appt);
      toast(res.message, res.ok ? (res.simulated ? 'info' : 'success') : 'error');
    } finally {
      setPrintingId(null);
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <SectionTitle title="Agenda" subtitle="Citas del día" />
        <Button size="sm" icon={<CalendarPlus className="h-4 w-4" />} onClick={() => setShowForm(true)}>
          Nueva cita
        </Button>
      </div>

      <Card className="p-3">
        <div className="flex items-center gap-2">
          <button
            aria-label="Día anterior"
            onClick={() => setDate((d) => addDaysISO(d, -1))}
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-surfacevar text-ink transition-[transform,background-color] duration-150 ease-out active:scale-95"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
          <div className="min-w-0 flex-1 text-center">
            <p className="truncate text-sm font-bold capitalize text-ink">{formatDateLong(date)}</p>
            <input
              type="date"
              value={date}
              onChange={(e) => e.target.value && setDate(e.target.value)}
              className="mt-0.5 rounded-lg border border-transparent bg-transparent px-1 text-xs text-muted outline-none focus:border-outline"
              aria-label="Elegir fecha"
            />
          </div>
          <button
            aria-label="Día siguiente"
            onClick={() => setDate((d) => addDaysISO(d, 1))}
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-surfacevar text-ink transition-[transform,background-color] duration-150 ease-out active:scale-95"
          >
            <ChevronRight className="h-5 w-5" />
          </button>
        </div>
        {date !== todayISO() && (
          <button
            onClick={() => setDate(todayISO())}
            className="mx-auto mt-2 block rounded-full bg-primarycontainer px-3 py-1 text-xs font-bold text-deepblue transition-transform duration-150 ease-out active:scale-95"
          >
            Volver a hoy
          </button>
        )}
      </Card>

      {appts.length === 0 ? (
        <EmptyState text="No hay citas para este día." icon={CalendarDays} />
      ) : (
        <div className="space-y-3">
          {appts.map((a) => (
            <Card key={a.id} className="space-y-3">
              <div className="flex items-start gap-3">
                <div className="w-[72px] shrink-0 rounded-xl bg-primarycontainer py-2 text-center">
                  <p className="text-sm font-extrabold leading-tight text-deepblue">{formatTime12(a.startTime)}</p>
                  <p className="mt-0.5 text-[11px] font-medium text-deepblue/70">{a.durationMinutes} min</p>
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-start justify-between gap-2">
                    <p className="truncate text-base font-bold text-ink">{a.clientName || 'Cliente'}</p>
                    <Badge tone={statusTone[a.status]}>{statusLabel[a.status]}</Badge>
                  </div>
                  <p className="mt-0.5 break-words text-sm text-muted">{a.serviceNames}</p>
                  <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted">
                    {a.barberName && (
                      <span className="flex items-center gap-1">
                        <User className="h-3.5 w-3.5" /> {a.barberName}
                      </span>
                    )}
                    {a.clientPhone && <span className="truncate">{a.clientPhone}</span>}
                    <span className="font-bold text-ink">{money(a.price, data.business.currency)}</span>
                  </div>
                  {a.observations && <p className="mt-1 text-xs italic text-muted">“{a.observations}”</p>}
                </div>
              </div>

              <div className="flex flex-wrap gap-1.5">
                {STATUSES.map((s) => (
                  <button
                    key={s}
                    onClick={() => setAppointmentStatus(a.id, s)}
                    className={cn(
                      'rounded-full px-3 py-1.5 text-xs font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                      a.status === s ? 'bg-electric text-white' : 'bg-surfacevar text-muted hover:text-ink',
                    )}
                  >
                    {statusLabel[s]}
                  </button>
                ))}
              </div>

              <div className="flex flex-wrap gap-2 border-t border-outline/60 pt-3">
                <Button size="sm" variant="secondary" icon={<MessageCircle className="h-4 w-4" />} onClick={() => sendReminder(a)}>
                  WhatsApp
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  loading={printingId === a.id}
                  icon={<Printer className="h-4 w-4" />}
                  onClick={() => reprint(a)}
                >
                  Imprimir
                </Button>
                <Button
                  size="sm"
                  variant="ghost"
                  icon={<Trash2 className="h-4 w-4" />}
                  className="text-danger hover:bg-[#fbe3e5]"
                  onClick={() => setToDelete(a)}
                >
                  Eliminar
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      {showForm && (
        <AppointmentModal
          defaultDate={date}
          onClose={() => setShowForm(false)}
          onSaved={(appt) => {
            setShowForm(false);
            void confirmOnWhatsApp(appt);
          }}
        />
      )}

      <Modal open={!!toDelete} title="Eliminar cita" onClose={() => setToDelete(null)}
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
          Se eliminará la cita de <span className="font-bold text-ink">{toDelete?.clientName}</span> del {toDelete ? formatDateLong(toDelete.date) : ''} a las {toDelete ? formatTime12(toDelete.startTime) : ''}. Esta acción no se puede deshacer.
        </p>
      </Modal>
    </div>
  );

  async function confirmOnWhatsApp(appt: Appointment) {
    toast('Cita guardada');
    if (appt.clientPhone.trim()) {
      const message = appointmentConfirmation(appt, data.business);
      await openWhatsApp(appt.clientPhone, message);
      pushNotification('WHATSAPP', 'Confirmación preparada', `${appt.clientName} · ${appt.serviceNames}`);
    }
  }
}

function AppointmentModal({
  defaultDate,
  onClose,
  onSaved,
}: {
  defaultDate: string;
  onClose: () => void;
  onSaved: (appt: Appointment) => void;
}) {
  const { data, createAppointment } = useApp();
  const [clientId, setClientId] = useState<string | null>(null);
  const [clientQuery, setClientQuery] = useState('');
  const [clientPhone, setClientPhone] = useState('');
  const [barberId, setBarberId] = useState<string | null>(null);
  const [serviceIds, setServiceIds] = useState<string[]>([]);
  const [date, setDate] = useState(defaultDate);
  const [timeText, setTimeText] = useState('10:00 AM');
  const [observations, setObservations] = useState('');
  const [error, setError] = useState('');

  const activeServices = data.services.filter((s) => s.isActive);
  const activeBarbers = data.barbers.filter((b) => b.isActive);
  const selectedClient = clientId ? data.clients.find((c) => c.id === clientId) : null;
  const query = clientQuery.trim().toLowerCase();
  const suggestions =
    !selectedClient && query.length >= 2
      ? data.clients
          .filter((c) => c.fullName.toLowerCase().includes(query) || c.phone.includes(query))
          .slice(0, 5)
      : [];
  const total = activeServices.filter((s) => serviceIds.includes(s.id)).reduce((sum, s) => sum + s.price, 0);
  const duration = activeServices
    .filter((s) => serviceIds.includes(s.id))
    .reduce((sum, s) => sum + (s.durationMinutes > 0 ? s.durationMinutes : data.business.defaultDuration), 0);

  function toggleService(id: string) {
    setServiceIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
    setError('');
  }

  function submit() {
    const name = (selectedClient?.fullName ?? clientQuery).trim();
    const phone = (selectedClient?.phone ?? clientPhone).trim();
    if (!name) {
      setError('Escribe el nombre del cliente o elige uno de la lista');
      return;
    }
    if (serviceIds.length === 0) {
      setError('Selecciona al menos un servicio');
      return;
    }
    const parsedTime = parseTimeInput(timeText);
    if (!parsedTime) {
      setError('Escribe una hora válida, por ejemplo 6:05 PM');
      return;
    }
    if (!date) {
      setError('Elige la fecha de la cita');
      return;
    }
    const appt = createAppointment({
      clientId: selectedClient?.id ?? null,
      clientName: name,
      clientPhone: phone,
      barberId,
      serviceIds,
      date,
      startTime: parsedTime,
      observations,
    });
    onSaved(appt);
  }

  return (
    <Modal
      open
      title="Nueva cita"
      onClose={onClose}
      wide
      footer={
        <>
          <Button variant="ghost" onClick={onClose}>Cancelar</Button>
          <Button icon={<Check className="h-4 w-4" />} onClick={submit}>Guardar cita</Button>
        </>
      }
    >
      <div className="space-y-4">
        <div>
          <Field label="Cliente" required hint="Busca uno registrado o escribe el nombre de un cliente nuevo.">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
              <Input
                value={selectedClient?.fullName ?? clientQuery}
                onChange={(e) => {
                  setClientQuery(e.target.value);
                  setClientId(null);
                  setError('');
                }}
                placeholder="Nombre o teléfono"
                className="pl-10 pr-9"
                autoCapitalize="words"
              />
              {selectedClient && (
                <button
                  type="button"
                  aria-label="Quitar cliente"
                  onClick={() => { setClientId(null); setClientQuery(''); setClientPhone(''); }}
                  className="absolute right-2 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-lg text-muted active:scale-95"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>
          </Field>
          {suggestions.length > 0 && (
            <div className="mt-2 overflow-hidden rounded-xl border border-outline bg-white">
              {suggestions.map((c) => (
                <button
                  key={c.id}
                  type="button"
                  onClick={() => {
                    setClientId(c.id);
                    setClientQuery(c.fullName);
                    setClientPhone(c.phone);
                    setError('');
                  }}
                  className="flex w-full items-center justify-between gap-2 border-b border-outline/50 px-3 py-2.5 text-left last:border-b-0 hover:bg-lightbg"
                >
                  <span className="min-w-0">
                    <span className="block truncate text-sm font-semibold text-ink">{c.fullName}</span>
                    <span className="block text-xs text-muted">{c.phone || 'Sin teléfono'}</span>
                  </span>
                  <span className="shrink-0 text-xs text-muted">{c.visits} visitas</span>
                </button>
              ))}
            </div>
          )}
          {!selectedClient && (
            <div className="mt-2">
              <Input
                value={clientPhone}
                onChange={(e) => setClientPhone(e.target.value)}
                placeholder="Teléfono del cliente (WhatsApp)"
                inputMode="tel"
                type="tel"
              />
            </div>
          )}
        </div>

        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">Servicios *</p>
          {activeServices.length === 0 ? (
            <p className="text-xs text-muted">No hay servicios activos. Créalos en Servicios.</p>
          ) : (
            <div className="grid gap-2 sm:grid-cols-2">
              {activeServices.map((s) => {
                const on = serviceIds.includes(s.id);
                return (
                  <button
                    key={s.id}
                    type="button"
                    onClick={() => toggleService(s.id)}
                    className={cn(
                      'flex items-center justify-between gap-2 rounded-xl border px-3 py-2.5 text-left transition-[border-color,background-color,transform] duration-150 ease-out active:scale-[0.98]',
                      on ? 'border-electric bg-primarycontainer' : 'border-outline bg-white hover:bg-lightbg',
                    )}
                  >
                    <span className="min-w-0">
                      <span className="block truncate text-sm font-semibold text-ink">{s.name}</span>
                      <span className="block text-xs text-muted">{s.durationMinutes || data.business.defaultDuration} min</span>
                    </span>
                    <span className="shrink-0 text-sm font-bold text-electric">{money(s.price, data.business.currency)}</span>
                  </button>
                );
              })}
            </div>
          )}
        </div>

        <Field label="Barbero (opcional)">
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setBarberId(null)}
              className={cn(
                'rounded-full px-3 py-1.5 text-xs font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                barberId === null ? 'bg-electric text-white' : 'bg-surfacevar text-muted',
              )}
            >
              Sin asignar
            </button>
            {activeBarbers.map((b) => (
              <button
                key={b.id}
                type="button"
                onClick={() => setBarberId(b.id)}
                className={cn(
                  'rounded-full px-3 py-1.5 text-xs font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                  barberId === b.id ? 'bg-electric text-white' : 'bg-surfacevar text-muted',
                )}
              >
                {b.name}
              </button>
            ))}
          </div>
        </Field>

        <div className="grid grid-cols-2 gap-3">
          <Field label="Fecha" required>
            <Input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          </Field>
          <Field label="Hora (ej. 6:05 PM)" required>
            <Input value={timeText} onChange={(e) => setTimeText(e.target.value)} placeholder="10:00 AM" />
          </Field>
        </div>

        <Field label="Observaciones">
          <Textarea value={observations} onChange={(e) => setObservations(e.target.value)} placeholder="Notas para el barbero" className="min-h-[64px]" />
        </Field>

        <div className="flex items-center justify-between rounded-2xl bg-lightbg px-4 py-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-muted">Total</p>
            <p className="text-xl font-extrabold text-electric">{money(total, data.business.currency)}</p>
          </div>
          <div className="text-right">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted">Duración</p>
            <p className="text-sm font-bold text-ink">{duration || data.business.defaultDuration} min</p>
          </div>
        </div>

        {error && (
          <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>
        )}
      </div>
    </Modal>
  );
}
