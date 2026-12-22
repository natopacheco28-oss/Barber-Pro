import { useMemo, useState } from 'react';
import { MessageCircle, Phone, Search, Trash2, UserPlus, Users } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Client } from '../lib/types';
import { Button, Card, EmptyState, Field, Input, Modal, Textarea } from '../components/ui';
import { money } from '../lib/format';
import { clientGreeting, openWhatsApp } from '../lib/whatsapp';

function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  return (parts[0][0] + (parts[1]?.[0] ?? '')).toUpperCase();
}

export function ClientsScreen() {
  const { data, toast, deleteClient } = useApp();
  const [query, setQuery] = useState('');
  const [modal, setModal] = useState<{ mode: 'new' } | { mode: 'edit'; client: Client } | null>(null);
  const [toDelete, setToDelete] = useState<Client | null>(null);

  const list = useMemo(() => {
    const q = query.trim().toLowerCase();
    return [...data.clients]
      .filter((c) => !q || c.fullName.toLowerCase().includes(q) || c.phone.includes(q))
      .sort((a, b) => a.fullName.localeCompare(b.fullName));
  }, [data.clients, query]);

  async function whatsapp(c: Client) {
    if (!c.phone.trim()) {
      toast('Este cliente no tiene teléfono', 'error');
      return;
    }
    const ok = await openWhatsApp(c.phone, clientGreeting(c));
    toast(ok ? 'Mensaje listo en WhatsApp' : 'No se pudo abrir WhatsApp', ok ? 'success' : 'error');
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-extrabold tracking-tight text-ink">Clientes</h2>
          <p className="text-xs text-muted">{data.clients.length} registrados</p>
        </div>
        <Button size="sm" icon={<UserPlus className="h-4 w-4" />} onClick={() => setModal({ mode: 'new' })}>
          Nuevo
        </Button>
      </div>

      <div className="relative">
        <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
        <Input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Buscar por nombre o teléfono"
          className="pl-10"
        />
      </div>

      {list.length === 0 ? (
        <EmptyState text={query ? 'Sin coincidencias.' : 'Aún no hay clientes. Agrega el primero.'} icon={Users} />
      ) : (
        <div className="space-y-2.5">
          {list.map((c) => (
            <Card key={c.id} onClick={() => setModal({ mode: 'edit', client: c })} className="flex items-center gap-3 p-3.5">
              <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-primarycontainer text-sm font-extrabold text-deepblue">
                {initials(c.fullName)}
              </span>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-bold text-ink">{c.fullName}</p>
                <p className="mt-0.5 flex items-center gap-1 truncate text-xs text-muted">
                  <Phone className="h-3 w-3 shrink-0" /> {c.phone || 'Sin teléfono'}
                </p>
                <p className="mt-0.5 truncate text-xs text-muted">
                  {c.visits} visitas · {money(c.totalSpent, data.business.currency)} · {c.points} pts
                </p>
              </div>
              <button
                type="button"
                aria-label={`WhatsApp a ${c.fullName}`}
                onClick={(e) => { e.stopPropagation(); void whatsapp(c); }}
                className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-secondarycontainer text-[#0e5b52] transition-transform duration-150 ease-out active:scale-95"
              >
                <MessageCircle className="h-5 w-5" />
              </button>
              <button
                type="button"
                aria-label={`Eliminar a ${c.fullName}`}
                onClick={(e) => { e.stopPropagation(); setToDelete(c); }}
                className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#fbe3e5] text-danger transition-transform duration-150 ease-out active:scale-95"
              >
                <Trash2 className="h-5 w-5" />
              </button>
            </Card>
          ))}
        </div>
      )}

      {modal && (
        <ClientModal
          client={modal.mode === 'edit' ? modal.client : null}
          onClose={() => setModal(null)}
        />
      )}

      <Modal
        open={!!toDelete}
        title="Eliminar cliente"
        onClose={() => setToDelete(null)}
        footer={
          <>
            <Button variant="ghost" onClick={() => setToDelete(null)}>Cancelar</Button>
            <Button
              variant="danger"
              onClick={() => {
                if (toDelete) deleteClient(toDelete.id);
                setToDelete(null);
                toast('Cliente eliminado');
              }}
            >
              Eliminar
            </Button>
          </>
        }
      >
        <p className="text-sm text-muted">
          Se eliminará a <span className="font-bold text-ink">{toDelete?.fullName}</span> del directorio. Las ventas y citas anteriores se conservan. Esta acción no se puede deshacer.
        </p>
      </Modal>
    </div>
  );
}

function ClientModal({ client, onClose }: { client: Client | null; onClose: () => void }) {
  const { data, saveClient, deleteClient, toast } = useApp();
  const [fullName, setFullName] = useState(client?.fullName ?? '');
  const [phone, setPhone] = useState(client?.phone ?? '');
  const [preferences, setPreferences] = useState(client?.preferences ?? '');
  const [notes, setNotes] = useState(client?.notes ?? '');
  const [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  function save() {
    if (!fullName.trim()) {
      setError('El nombre es obligatorio');
      return;
    }
    saveClient({ id: client?.id, fullName, phone, preferences, notes });
    toast(client ? 'Cliente actualizado' : 'Cliente agregado');
    onClose();
  }

  return (
    <Modal
      open
      title={client ? 'Cliente' : 'Nuevo cliente'}
      onClose={onClose}
      footer={
        confirmDelete ? (
          <>
            <Button variant="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</Button>
            <Button
              variant="danger"
              onClick={() => {
                if (client) deleteClient(client.id);
                toast('Cliente eliminado');
                onClose();
              }}
            >
              Eliminar definitivamente
            </Button>
          </>
        ) : (
          <>
            {client && (
              <Button
                variant="ghost"
                className="mr-auto text-danger hover:bg-[#fbe3e5]"
                icon={<Trash2 className="h-4 w-4" />}
                onClick={() => setConfirmDelete(true)}
              >
                Eliminar
              </Button>
            )}
            <Button variant="ghost" onClick={onClose}>Cancelar</Button>
            <Button onClick={save}>Guardar</Button>
          </>
        )
      }
    >
      <div className="space-y-3.5">
        {confirmDelete ? (
          <p className="text-sm text-muted">
            Se eliminará a <span className="font-bold text-ink">{client?.fullName}</span> del directorio. Las ventas y citas anteriores se conservan.
          </p>
        ) : (
          <>
            {client && (
              <div className="grid grid-cols-3 gap-2">
                <div className="rounded-xl bg-lightbg px-3 py-2 text-center">
                  <p className="text-lg font-extrabold text-ink">{client.visits}</p>
                  <p className="text-[11px] font-semibold uppercase text-muted">Visitas</p>
                </div>
                <div className="rounded-xl bg-lightbg px-3 py-2 text-center">
                  <p className="truncate text-lg font-extrabold text-ink">{money(client.totalSpent, data.business.currency)}</p>
                  <p className="text-[11px] font-semibold uppercase text-muted">Gastado</p>
                </div>
                <div className="rounded-xl bg-[#f8ecd3] px-3 py-2 text-center">
                  <p className="text-lg font-extrabold text-[#7a5a18]">{client.points}</p>
                  <p className="text-[11px] font-semibold uppercase text-[#7a5a18]">Puntos</p>
                </div>
              </div>
            )}
            <Field label="Nombre completo" required>
              <Input value={fullName} onChange={(e) => { setFullName(e.target.value); setError(''); }} placeholder="Nombre y apellidos" autoCapitalize="words" />
            </Field>
            <Field label="Teléfono">
              <Input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="10 dígitos o con código de país" inputMode="tel" type="tel" />
            </Field>
            <Field label="Preferencias">
              <Input value={preferences} onChange={(e) => setPreferences(e.target.value)} placeholder="Ej. Fade clásico, barba corta" />
            </Field>
            <Field label="Observaciones">
              <Textarea value={notes} onChange={(e) => setNotes(e.target.value)} className="min-h-[64px]" />
            </Field>
            {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}
          </>
        )}
      </div>
    </Modal>
  );
}
