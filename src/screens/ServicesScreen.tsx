import { useState } from 'react';
import { Plus, Scissors, Trash2 } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Service } from '../lib/types';
import { Button, Card, EmptyState, Field, Input, Modal, Textarea, cn } from '../components/ui';
import { money } from '../lib/format';

export function ServicesScreen() {
  const { data } = useApp();
  const [modal, setModal] = useState<{ mode: 'new' } | { mode: 'edit'; service: Service } | null>(null);

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-extrabold tracking-tight text-ink">Servicios</h2>
          <p className="text-xs text-muted">{data.services.length} en el catálogo</p>
        </div>
        <Button size="sm" icon={<Plus className="h-4 w-4" />} onClick={() => setModal({ mode: 'new' })}>
          Nuevo servicio
        </Button>
      </div>
      {data.services.length === 0 ? (
        <EmptyState text="No hay servicios. Crea el primero para agendar y cobrar." icon={Scissors} />
      ) : (
        <div className="grid gap-2.5 sm:grid-cols-2">
          {data.services.map((s) => (
            <Card key={s.id} onClick={() => setModal({ mode: 'edit', service: s })} className="flex items-center gap-3 p-3.5">
              <span className={cn('flex h-10 w-10 shrink-0 items-center justify-center rounded-xl', s.isActive ? 'bg-primarycontainer text-electric' : 'bg-surfacevar text-muted')}>
                <Scissors className="h-5 w-5" />
              </span>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-bold text-ink">{s.name}</p>
                <p className="truncate text-xs text-muted">
                  {s.durationMinutes || data.business.defaultDuration} min{s.isActive ? '' : ' · Inactivo'}
                </p>
              </div>
              <p className="shrink-0 text-sm font-extrabold text-electric">{money(s.price, data.business.currency)}</p>
            </Card>
          ))}
        </div>
      )}
      {modal && (
        <ServiceModal
          service={modal.mode === 'edit' ? modal.service : null}
          onClose={() => setModal(null)}
        />
      )}
    </div>
  );
}

function ServiceModal({ service, onClose }: { service: Service | null; onClose: () => void }) {
  const { data, saveService, deleteService, toast } = useApp();
  const [name, setName] = useState(service?.name ?? '');
  const [description, setDescription] = useState(service?.description ?? '');
  const [price, setPrice] = useState(service ? String(service.price) : '');
  const [duration, setDuration] = useState(service ? String(service.durationMinutes) : String(data.business.defaultDuration));
  const [category, setCategory] = useState(service?.category ?? 'General');
  const [isActive, setIsActive] = useState(service?.isActive ?? true);
  const [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  function save() {
    if (!name.trim()) {
      setError('El nombre es obligatorio');
      return;
    }
    const p = Number(price.replace(',', '.')) || 0;
    const d = Number(duration) || 0;
    saveService({ id: service?.id, name, description, price: p, durationMinutes: d, category, isActive });
    toast(service ? 'Servicio actualizado' : 'Servicio creado');
    onClose();
  }

  return (
    <Modal
      open
      title={service ? 'Editar servicio' : 'Nuevo servicio'}
      onClose={onClose}
      footer={
        confirmDelete ? (
          <>
            <Button variant="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</Button>
            <Button variant="danger" onClick={() => { if (service) deleteService(service.id); toast('Servicio eliminado'); onClose(); }}>
              Eliminar definitivamente
            </Button>
          </>
        ) : (
          <>
            {service && (
              <Button variant="ghost" className="mr-auto text-danger hover:bg-[#fbe3e5]" icon={<Trash2 className="h-4 w-4" />} onClick={() => setConfirmDelete(true)}>
                Eliminar
              </Button>
            )}
            <Button variant="ghost" onClick={onClose}>Cancelar</Button>
            <Button onClick={save}>Guardar</Button>
          </>
        )
      }
    >
      {confirmDelete ? (
        <p className="text-sm text-muted">Se eliminará <span className="font-bold text-ink">{service?.name}</span>. Las citas y ventas anteriores se conservan.</p>
      ) : (
        <div className="space-y-3.5">
          <Field label="Nombre" required>
            <Input value={name} onChange={(e) => { setName(e.target.value); setError(''); }} placeholder="Ej. Corte clásico" />
          </Field>
          <Field label="Descripción">
            <Textarea value={description} onChange={(e) => setDescription(e.target.value)} className="min-h-[64px]" />
          </Field>
          <div className="grid grid-cols-2 gap-3">
            <Field label="Precio">
              <div className="relative">
                <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-muted">$</span>
                <Input value={price} onChange={(e) => setPrice(e.target.value.replace(/[^0-9.]/g, ''))} placeholder="0.00" inputMode="decimal" className="pl-8" />
              </div>
            </Field>
            <Field label="Duración (min)">
              <Input value={duration} onChange={(e) => setDuration(e.target.value.replace(/[^0-9]/g, ''))} placeholder="30" inputMode="numeric" />
            </Field>
          </div>
          <Field label="Categoría">
            <Input value={category} onChange={(e) => setCategory(e.target.value)} placeholder="General" />
          </Field>
          <label className="flex items-center justify-between rounded-xl bg-lightbg px-3.5 py-3">
            <span className="text-sm font-semibold text-ink">Servicio activo</span>
            <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} className="h-5 w-5 accent-electric" />
          </label>
          {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}
        </div>
      )}
    </Modal>
  );
}
