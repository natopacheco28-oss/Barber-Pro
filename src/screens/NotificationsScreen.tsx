import { useEffect, useMemo, useState } from 'react';
import { Bell, BellRing, CheckCheck, MessageCircle } from 'lucide-react';
import { useApp } from '../store/AppContext';
import { Badge, Button, Card, EmptyState, Field, Input, SectionTitle, cn } from '../components/ui';
import { formatTimestamp, formatTime12, todayISO } from '../lib/format';
import { appointmentReminder, openWhatsApp } from '../lib/whatsapp';
import {
  getSystemNotificationPermission,
  requestSystemNotificationPermission,
  type SystemPermission,
} from '../lib/reminders';

const PRESETS = [60, 30, 20, 10];

const typeLabel = {
  APPOINTMENT: 'Cita',
  REMINDER: 'Recordatorio',
  WHATSAPP: 'WhatsApp',
  SYSTEM: 'Sistema',
  SALE: 'Venta',
} as const;

const typeTone = {
  APPOINTMENT: 'info',
  REMINDER: 'warning',
  WHATSAPP: 'success',
  SYSTEM: 'neutral',
  SALE: 'gold',
} as const;

export function NotificationsScreen() {
  const { data, updateNotificationPrefs, markAllNotificationsRead, markNotificationRead, pushNotification, toast } = useApp();
  const [custom, setCustom] = useState('');
  const [sysPermission, setSysPermission] = useState<SystemPermission>('prompt');
  const prefs = data.notificationPrefs;

  useEffect(() => {
    let active = true;
    void getSystemNotificationPermission().then((p) => {
      if (active) setSysPermission(p);
    });
    return () => {
      active = false;
    };
  }, []);

  const pending = useMemo(() => {
    if (!prefs.enabled) return [];
    const today = todayISO();
    const now = Date.now();
    return data.appointments
      .filter((a) => a.date === today && (a.status === 'PENDING' || a.status === 'CONFIRMED'))
      .filter((a) => {
        const [h, m] = a.startTime.split(':').map(Number);
        const [y, mo, d] = a.date.split('-').map(Number);
        const start = new Date(y, mo - 1, d, h || 0, m || 0).getTime();
        const diffMin = (start - now) / 60000;
        return diffMin >= -1 && diffMin <= prefs.minutesBefore;
      })
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
  }, [data.appointments, prefs]);

  async function enableSystemNotifications(showToast = true): Promise<boolean> {
    if (sysPermission === 'unsupported') {
      if (showToast) toast('Este dispositivo no permite notificaciones del sistema', 'error');
      return false;
    }
    try {
      const granted = await requestSystemNotificationPermission();
      setSysPermission(granted ? 'granted' : 'denied');
      if (showToast) {
        toast(
          granted ? 'Notificaciones del sistema activadas' : 'Permiso no concedido',
          granted ? 'success' : 'info',
        );
      }
      return granted;
    } catch {
      if (showToast) toast('No se pudo activar', 'error');
      return false;
    }
  }

  async function toggleReminders() {
    const next = !prefs.enabled;
    updateNotificationPrefs({ enabled: next });
    // Al encender se pide el permiso del teléfono. Si se niega, el interruptor vuelve a apagado.
    if (!next || sysPermission === 'granted' || sysPermission === 'unsupported') return;
    const granted = await enableSystemNotifications(false);
    if (!granted) {
      updateNotificationPrefs({ enabled: false });
      toast('Da permiso de notificaciones al teléfono para activar los avisos', 'error');
    }
  }

  async function remind(appt: (typeof pending)[number]) {
    if (!appt.clientPhone.trim()) {
      toast('El cliente no tiene teléfono', 'error');
      return;
    }
    const ok = await openWhatsApp(appt.clientPhone, appointmentReminder(appt, data.business));
    if (ok) {
      pushNotification('WHATSAPP', 'Recordatorio preparado', `${appt.clientName} · ${appt.serviceNames}`);
      toast('Mensaje listo en WhatsApp. Presiona enviar.');
    } else toast('No se pudo abrir WhatsApp', 'error');
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-extrabold tracking-tight text-ink">Notificaciones</h2>
          <p className="text-xs text-muted">{data.notifications.filter((n) => !n.read).length} sin leer</p>
        </div>
        <Button size="sm" variant="outline" icon={<CheckCheck className="h-4 w-4" />} onClick={markAllNotificationsRead}>
          Marcar leídas
        </Button>
      </div>

      <Card className="space-y-4">
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0">
            <p className="flex items-center gap-2 text-sm font-bold text-ink">
              <BellRing className="h-4 w-4 text-electric" /> Recordatorios de cita
            </p>
            <p className="mt-0.5 text-xs text-muted">Avisa en la barra del teléfono y en la campanita antes de la cita.</p>
          </div>
          <div className="flex shrink-0 flex-col items-center gap-1">
            <button
              type="button"
              role="switch"
              aria-checked={prefs.enabled}
              aria-label="Activar o desactivar recordatorios de cita"
              onClick={() => { void toggleReminders(); }}
              className={cn(
                'relative inline-flex h-8 w-14 items-center rounded-full p-1 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-electric/50 focus-visible:ring-offset-2',
                prefs.enabled ? 'bg-electric' : 'bg-outline',
              )}
            >
              <span
                className={cn(
                  'block h-6 w-6 rounded-full bg-white shadow-sm transition-transform duration-200 ease-out',
                  prefs.enabled ? 'translate-x-6' : 'translate-x-0',
                )}
              />
            </button>
            <span className="text-[11px] font-semibold text-muted">
              {prefs.enabled ? 'Activado' : 'Desactivado'}
            </span>
          </div>
        </div>

        <div>
          <p className="mb-1.5 text-xs font-semibold uppercase tracking-wide text-muted">Avisar con anticipación</p>
          <div className="flex flex-wrap gap-2">
            {PRESETS.map((m) => (
              <button
                key={m}
                type="button"
                disabled={!prefs.enabled}
                onClick={() => updateNotificationPrefs({ minutesBefore: m })}
                className={cn(
                  'rounded-full px-3.5 py-2 text-sm font-semibold transition-[background-color,color,transform] duration-150 ease-out active:scale-95 disabled:opacity-50',
                  prefs.minutesBefore === m ? 'bg-electric text-white' : 'bg-surfacevar text-muted',
                )}
              >
                {m} min
              </button>
            ))}
          </div>
        </div>

        <div className="flex items-end gap-2">
          <Field label="Personalizado (min)" className="flex-1">
            <Input
              value={custom}
              onChange={(e) => setCustom(e.target.value.replace(/[^0-9]/g, ''))}
              placeholder={`${prefs.minutesBefore}`}
              inputMode="numeric"
              disabled={!prefs.enabled}
            />
          </Field>
          <Button
            variant="outline"
            disabled={!prefs.enabled || Number(custom) < 1 || Number(custom) > 1440}
            onClick={() => {
              const n = Number(custom);
              if (n >= 1 && n <= 1440) {
                updateNotificationPrefs({ minutesBefore: n });
                toast(`Aviso configurado a ${n} minutos`);
                setCustom('');
              }
            }}
          >
            Aplicar
          </Button>
        </div>

        {sysPermission === 'granted' ? (
          <p className="flex items-center justify-center gap-1.5 rounded-xl bg-[#e2f5ee] px-3 py-2.5 text-xs font-semibold text-[#147a55]">
            <Bell className="h-4 w-4" /> Notificaciones del sistema activadas
          </p>
        ) : (
          <Button full variant="secondary" icon={<Bell className="h-4 w-4" />} onClick={() => { void enableSystemNotifications(); }}>
            Activar notificaciones del sistema
          </Button>
        )}
      </Card>

      {pending.length > 0 && (
        <div>
          <SectionTitle title="Pendientes por recordar" subtitle={`Citas dentro de ${prefs.minutesBefore} minutos`} />
          <div className="space-y-2.5">
            {pending.map((a) => (
              <Card key={a.id} className="space-y-3 border-warning/40 bg-[#fffbf4]">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-bold text-ink">{a.clientName || 'Cliente'}</p>
                    <p className="truncate text-xs text-muted">{a.serviceNames}</p>
                    <p className="mt-0.5 text-xs font-semibold text-[#a86a12]">
                      Cita a las {formatTime12(a.startTime)}
                    </p>
                  </div>
                  <Badge tone="warning">Próxima</Badge>
                </div>
                <Button size="sm" variant="secondary" icon={<MessageCircle className="h-4 w-4" />} onClick={() => remind(a)}>
                  Avisar por WhatsApp
                </Button>
              </Card>
            ))}
          </div>
        </div>
      )}

      <div>
        <SectionTitle title="Historial" />
        {data.notifications.length === 0 ? (
          <EmptyState text="Sin notificaciones." icon={Bell} />
        ) : (
          <div className="space-y-2">
            {data.notifications.map((n) => (
              <Card
                key={n.id}
                onClick={() => markNotificationRead(n.id)}
                className={cn('flex items-start gap-3 p-3.5', !n.read && 'border-electric/40 bg-[#f7f9ff]')}
              >
                <span className={cn('mt-1.5 h-2 w-2 shrink-0 rounded-full', n.read ? 'bg-transparent' : 'bg-electric')} />
                <div className="min-w-0 flex-1">
                  <div className="flex items-start justify-between gap-2">
                    <p className="truncate text-sm font-bold text-ink">{n.title}</p>
                    <Badge tone={typeTone[n.type]}>{typeLabel[n.type]}</Badge>
                  </div>
                  {n.body && <p className="mt-0.5 break-words text-xs text-muted">{n.body}</p>}
                  <p className="mt-1 text-[11px] text-muted">{formatTimestamp(n.createdAt)}</p>
                </div>
              </Card>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
