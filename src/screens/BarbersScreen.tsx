import { useState } from 'react';
import { Plus, Trash2, User } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Barber } from '../lib/types';
import { Button, Card, EmptyState, Field, Input, Modal, cn } from '../components/ui';
import { money } from '../lib/format';

export function BarbersScreen() {
  const { data } = useApp();
  const [modal, setModal] = useState<{ mode: 'new' } | { mode: 'edit'; barber: Barber } | null>(null);

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-extrabold tracking-tight text-ink">Barberos</h2>
          <p className="text-xs text-muted">{data.barbers.length} en el equipo</p>
        </div>
        <Button size="sm" icon={<Plus className="h-4 w-4" />} onClick={() => setModal({ mode: 'new' })}>
          Nuevo barbero
        </Button>
      </div>
      {data.barbers.length === 0 ? (
        <EmptyState text="No hay barberos registrados." icon={User} />
      ) : (
        <div className="space-y-2.5">
          {data.barbers.map((b) => (
            <Card key={b.id} onClick={() => setModal({ mode: 'edit', barber: b })} className="flex items-center gap-3 p-3.5">
              <span className={cn('flex h-11 w-11 shrink-0 items-center justify-center rounded-full text-sm font-extrabold', b.isActive ? 'bg-primarycontainer text-deepblue' : 'bg-surfacevar text-muted')}>
                {b.name.trim().charAt(0).toUpperCase() || '?'}
              </span>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-bold text-ink">{b.name}</p>
                <p className="truncate text-xs text-muted">
                  {b.specialties || 'Sin especialidades'}{b.isActive ? '' : ' · Inactivo'}
                </p>
              </div>
              <div className="shrink-0 text-right">
                <p className="text-sm font-extrabold text-electric">
                  {b.commissionType === 'PERCENT' ? `${b.commissionValue}%` : money(b.commissionValue, data.business.currency)}
                </p>
                <p className="text-[11px] text-muted">Comisión</p>
              </div>
            </Card>
          ))}
        </div>
      )}
      {modal && (
        <BarberModal barber={modal.mode === 'edit' ? modal.barber : null} onClose={() => setModal(null)} />
      )}
    </div>
  );
}

function BarberModal({ barber, onClose }: { barber: Barber | null; onClose: () => void }) {
  const { saveBarber, deleteBarber, toast } = useApp();
  const [name, setName] = useState(barber?.name ?? '');
  const [phone, setPhone] = useState(barber?.phone ?? '');
  const [specialties, setSpecialties] = useState(barber?.specialties ?? '');
  const [commissionType, setCommissionType] = useState<'PERCENT' | 'FIXED'>(barber?.commissionType ?? 'PERCENT');
  const [commissionValue, setCommissionValue] = useState(barber ? String(barber.commissionValue) : '');
  const [isActive, setIsActive] = useState(barber?.isActive ?? true);
  const [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  function save() {
    if (!name.trim()) {
      setError('El nombre es obligatorio');
      return;
    }
    saveBarber({
      id: barber?.id,
      name,
      phone,
      specialties,
      isActive,
      commissionType,
      commissionValue: Number(commissionValue.replace(',', '.')) || 0,
    });
    toast(barber ? 'Barbero actualizado' : 'Barbero agregado');
    onClose();
  }

  return (
    <Modal
      open
      title={barber ? 'Editar barbero' : 'Nuevo barbero'}
      onClose={onClose}
      footer={
        confirmDelete ? (
          <>
            <Button variant="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</Button>
            <Button variant="danger" onClick={() => { if (barber) deleteBarber(barber.id); toast('Barbero eliminado'); onClose(); }}>
              Eliminar definitivamente
            </Button>
          </>
        ) : (
          <>
            {barber && (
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
        <p className="text-sm text-muted">Se eliminará a <span className="font-bold text-ink">{barber?.name}</span>. El historial de movimientos se conserva.</p>
      ) : (
        <div className="space-y-3.5">
          <Field label="Nombre" required>
            <Input value={name} onChange={(e) => { setName(e.target.value); setError(''); }} placeholder="Nombre del barbero" autoCapitalize="words" />
          </Field>
          <Field label="Teléfono">
            <Input value={phone} onChange={(e) => setPhone(e.target.value)} inputMode="tel" type="tel" placeholder="Teléfono" />
          </Field>
          <Field label="Especialidades">
            <Input value={specialties} onChange={(e) => setSpecialties(e.target.value)} placeholder="Ej. Fade, barba, tintes" />
          </Field>
          <div>
            <p className="mb-1.5 text-sm font-semibold text-ink">Comisión</p>
            <div className="flex gap-2">
              {(['PERCENT', 'FIXED'] as const).map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => setCommissionType(t)}
                  className={cn(
                    'rounded-full px-3.5 py-2 text-sm font-semibold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                    commissionType === t ? 'bg-electric text-white' : 'bg-surfacevar text-muted',
                  )}
                >
                  {t === 'PERCENT' ? 'Porcentaje %' : 'Fijo por corte'}
                </button>
              ))}
            </div>
          </div>
          <Field label={commissionType === 'PERCENT' ? 'Comisión (%)' : 'Comisión por corte ($)'}>
            <Input
              value={commissionValue}
              onChange={(e) => setCommissionValue(e.target.value.replace(/[^0-9.]/g, ''))}
              inputMode="decimal"
              placeholder="0"
            />
          </Field>
          <label className="flex items-center justify-between rounded-xl bg-lightbg px-3.5 py-3">
            <span className="text-sm font-semibold text-ink">Activo</span>
            <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} className="h-5 w-5 accent-electric" />
          </label>
          {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}
        </div>
      )}
    </Modal>
  );
}
