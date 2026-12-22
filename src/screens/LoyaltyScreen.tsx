import { useState } from 'react';
import { Gift, Plus, Save, Star, Trash2 } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Reward } from '../lib/types';
import { Badge, Button, Card, EmptyState, Field, Input, Modal, SectionTitle } from '../components/ui';

export function LoyaltyScreen() {
  const { data, updateLoyalty, toast, saveReward, deleteReward } = useApp();
  const [pointsPerVisit, setPointsPerVisit] = useState(String(data.loyalty.pointsPerVisit));
  const [pointsPerPeso, setPointsPerPeso] = useState(String(data.loyalty.pointsPerPeso));
  const [pointValue, setPointValue] = useState(String(data.loyalty.pointValue));
  const [minRedeem, setMinRedeem] = useState(String(data.loyalty.minRedeem));
  const [modal, setModal] = useState<{ mode: 'new' } | { mode: 'edit'; reward: Reward } | null>(null);

  const topClients = [...data.clients].sort((a, b) => b.points - a.points).filter((c) => c.points > 0).slice(0, 5);

  function save() {
    updateLoyalty({
      pointsPerVisit: Math.max(0, Math.round(Number(pointsPerVisit) || 0)),
      pointsPerPeso: Math.max(0, Number(pointsPerPeso.replace(',', '.')) || 0),
      pointValue: Math.max(0, Number(pointValue.replace(',', '.')) || 0),
      minRedeem: Math.max(0, Math.round(Number(minRedeem) || 0)),
    });
    toast('Reglas de fidelidad guardadas');
  }

  return (
    <div className="space-y-4">
      <div className="overflow-hidden rounded-3xl bg-gradient-to-br from-deepblue to-electric p-5 text-white shadow-fab">
        <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-white/75">
          <Star className="h-4 w-4 text-gold" /> Programa de puntos
        </div>
        <p className="mt-2 text-2xl font-extrabold">{data.clients.reduce((s, c) => s + c.points, 0)} pts</p>
        <p className="mt-0.5 text-sm text-white/80">Repartidos entre {data.clients.length} clientes</p>
      </div>

      <Card>
        <SectionTitle title="Reglas de acumulación" subtitle="Se aplican en cada cobro con cliente registrado." />
        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Puntos por visita" hint="Se suman cada vez que el cliente completa una visita.">
            <Input value={pointsPerVisit} onChange={(e) => setPointsPerVisit(e.target.value.replace(/[^0-9]/g, ''))} inputMode="numeric" />
          </Field>
          <Field label="Puntos por peso gastado" hint="Ej. 0.1 = 1 punto cada $10.">
            <Input value={pointsPerPeso} onChange={(e) => setPointsPerPeso(e.target.value.replace(/[^0-9.]/g, ''))} inputMode="decimal" />
          </Field>
          <Field label="Valor de cada punto" hint="Cuánto vale 1 punto al canjear.">
            <Input value={pointValue} onChange={(e) => setPointValue(e.target.value.replace(/[^0-9.]/g, ''))} inputMode="decimal" />
          </Field>
          <Field label="Mínimo para canjear" hint="Puntos mínimos antes de poder canjear.">
            <Input value={minRedeem} onChange={(e) => setMinRedeem(e.target.value.replace(/[^0-9]/g, ''))} inputMode="numeric" />
          </Field>
        </div>
        <Button full className="mt-3" icon={<Save className="h-4 w-4" />} onClick={save}>Guardar configuración</Button>
      </Card>

      <div>
        <SectionTitle
          title="Recompensas"
          action={
            <Button size="sm" variant="outline" icon={<Plus className="h-4 w-4" />} onClick={() => setModal({ mode: 'new' })}>
              Nueva
            </Button>
          }
        />
        {data.rewards.length === 0 ? (
          <EmptyState text="Sin recompensas. Crea la primera." icon={Gift} />
        ) : (
          <div className="space-y-2.5">
            {data.rewards.map((r) => (
              <Card key={r.id} onClick={() => setModal({ mode: 'edit', reward: r })} className="flex items-center gap-3 p-3.5">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#f8ecd3] text-[#a1741f]">
                  <Gift className="h-5 w-5" />
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-bold text-ink">{r.name}</p>
                  <p className="text-xs text-muted">
                    {[
                      r.pointsRequired > 0 ? `${r.pointsRequired} puntos` : '',
                      r.visitsRequired > 0 ? `${r.visitsRequired} visitas` : '',
                    ].filter(Boolean).join(' · ') || 'Sin requisito'}
                  </p>
                </div>
                <Badge tone={r.isActive ? 'success' : 'neutral'}>{r.isActive ? 'Disponible' : 'Inactiva'}</Badge>
              </Card>
            ))}
          </div>
        )}
      </div>

      {topClients.length > 0 && (
        <Card>
          <SectionTitle title="Clientes con más puntos" />
          <div className="divide-y divide-outline/50">
            {topClients.map((c, i) => (
              <div key={c.id} className="flex items-center gap-3 py-2.5">
                <span className="w-5 text-sm font-extrabold text-muted">{i + 1}</span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold text-ink">{c.fullName}</p>
                  <p className="text-xs text-muted">{c.visits} visitas</p>
                </div>
                <Badge tone="gold">{c.points} pts</Badge>
              </div>
            ))}
          </div>
        </Card>
      )}

      {modal && (
        <RewardModal
          reward={modal.mode === 'edit' ? modal.reward : null}
          onClose={() => setModal(null)}
          onSave={(input) => { saveReward(input); toast('Recompensa guardada'); setModal(null); }}
          onDelete={(id) => { deleteReward(id); toast('Recompensa eliminada'); setModal(null); }}
        />
      )}
    </div>
  );
}

function RewardModal({
  reward,
  onClose,
  onSave,
  onDelete,
}: {
  reward: Reward | null;
  onClose: () => void;
  onSave: (input: Omit<Reward, 'id'> & { id?: string }) => void;
  onDelete: (id: string) => void;
}) {
  const [name, setName] = useState(reward?.name ?? '');
  const [points, setPoints] = useState(reward ? String(reward.pointsRequired) : '');
  const [visits, setVisits] = useState(reward ? String(reward.visitsRequired) : '');
  const [isActive, setIsActive] = useState(reward?.isActive ?? true);
  const [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  return (
    <Modal
      open
      title={reward ? 'Editar recompensa' : 'Nueva recompensa'}
      onClose={onClose}
      footer={
        confirmDelete ? (
          <>
            <Button variant="ghost" onClick={() => setConfirmDelete(false)}>Cancelar</Button>
            <Button variant="danger" onClick={() => reward && onDelete(reward.id)}>Eliminar</Button>
          </>
        ) : (
          <>
            {reward && (
              <Button variant="ghost" className="mr-auto text-danger hover:bg-[#fbe3e5]" icon={<Trash2 className="h-4 w-4" />} onClick={() => setConfirmDelete(true)}>
                Eliminar
              </Button>
            )}
            <Button variant="ghost" onClick={onClose}>Cancelar</Button>
            <Button
              onClick={() => {
                if (!name.trim()) { setError('El nombre es obligatorio'); return; }
                onSave({
                  id: reward?.id,
                  name,
                  pointsRequired: Math.max(0, Math.round(Number(points) || 0)),
                  visitsRequired: Math.max(0, Math.round(Number(visits) || 0)),
                  isActive,
                });
              }}
            >
              Guardar
            </Button>
          </>
        )
      }
    >
      {confirmDelete ? (
        <p className="text-sm text-muted">Se eliminará la recompensa <span className="font-bold text-ink">{reward?.name}</span>.</p>
      ) : (
        <div className="space-y-3.5">
          <Field label="Nombre" required>
            <Input value={name} onChange={(e) => { setName(e.target.value); setError(''); }} placeholder="Ej. Corte gratis" />
          </Field>
          <div className="grid grid-cols-2 gap-3">
            <Field label="Puntos requeridos">
              <Input value={points} onChange={(e) => setPoints(e.target.value.replace(/[^0-9]/g, ''))} inputMode="numeric" placeholder="0" />
            </Field>
            <Field label="Visitas requeridas">
              <Input value={visits} onChange={(e) => setVisits(e.target.value.replace(/[^0-9]/g, ''))} inputMode="numeric" placeholder="0" />
            </Field>
          </div>
          <label className="flex items-center justify-between rounded-xl bg-lightbg px-3.5 py-3">
            <span className="text-sm font-semibold text-ink">Disponible</span>
            <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} className="h-5 w-5 accent-electric" />
          </label>
          {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}
        </div>
      )}
    </Modal>
  );
}
