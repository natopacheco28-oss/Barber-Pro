import { useState } from 'react';
import { Lock, LockOpen, Wallet } from 'lucide-react';
import { useApp } from '../store/AppContext';
import { Button, Card, EmptyState, Field, Input, SectionTitle, cn } from '../components/ui';
import { formatTimestamp, money, startOfDay } from '../lib/format';

export function CashierScreen() {
  const { data, openRegister, closeRegister, toast } = useApp();
  const [openAmount, setOpenAmount] = useState('');
  const [closing, setClosing] = useState('');
  const [error, setError] = useState('');
  const open = data.registers.find((r) => r.status === 'OPEN') ?? null;
  const closed = data.registers.filter((r) => r.status === 'CLOSED');
  const currency = data.business.currency;

  const salesTotal = open ? open.movements.filter((m) => m.type === 'SALE').reduce((s, m) => s + m.amount, 0) : 0;
  const expected = open ? open.openingAmount + salesTotal : 0;
  const closingNum = closing.trim() ? Number(closing) : null;
  const diff = closingNum !== null ? closingNum - expected : null;
  const todaySales = data.sales.filter((s) => s.createdAt >= startOfDay(Date.now())).reduce((s, x) => s + x.total, 0);

  function handleOpen() {
    const n = Number(openAmount.replace(',', '.'));
    if (!openAmount.trim() || !Number.isFinite(n) || n < 0) {
      setError('Escribe un monto inicial válido');
      return;
    }
    openRegister(n);
    setOpenAmount('');
    setError('');
    toast('Caja abierta');
  }

  function handleClose() {
    if (closingNum === null || !Number.isFinite(closingNum) || closingNum < 0) {
      setError('Escribe el monto de cierre');
      return;
    }
    closeRegister(closingNum);
    setClosing('');
    setError('');
    toast('Caja cerrada');
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-base font-extrabold tracking-tight text-ink">Caja</h2>
        <p className="text-xs text-muted">Ventas de hoy: {money(todaySales, currency)}</p>
      </div>

      {!open ? (
        <Card className="space-y-4">
          <div className="flex items-center gap-2 text-sm font-bold text-ink">
            <LockOpen className="h-5 w-5 text-electric" /> Abrir caja
          </div>
          <Field label="Monto inicial" error={error || undefined}>
            <div className="relative">
              <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-muted">$</span>
              <Input
                value={openAmount}
                onChange={(e) => { setOpenAmount(e.target.value.replace(/[^0-9.]/g, '')); setError(''); }}
                placeholder="0.00"
                inputMode="decimal"
                className="pl-8"
              />
            </div>
          </Field>
          <Button full icon={<LockOpen className="h-4 w-4" />} onClick={handleOpen}>Abrir caja</Button>
        </Card>
      ) : (
        <>
          <Card className="space-y-3">
            <div className="flex items-center gap-2 text-sm font-bold text-ink">
              <Wallet className="h-5 w-5 text-success" /> Caja abierta
            </div>
            <p className="text-xs text-muted">Desde {formatTimestamp(open.openedAt)}</p>
            <div className="grid grid-cols-3 gap-2">
              <div className="rounded-xl bg-lightbg px-3 py-2">
                <p className="text-[11px] font-semibold uppercase text-muted">Apertura</p>
                <p className="truncate text-sm font-extrabold text-ink">{money(open.openingAmount, currency)}</p>
              </div>
              <div className="rounded-xl bg-[#e2f5ee] px-3 py-2">
                <p className="text-[11px] font-semibold uppercase text-[#147a55]">Ventas</p>
                <p className="truncate text-sm font-extrabold text-[#147a55]">{money(salesTotal, currency)}</p>
              </div>
              <div className="rounded-xl bg-primarycontainer px-3 py-2">
                <p className="text-[11px] font-semibold uppercase text-deepblue">Esperado</p>
                <p className="truncate text-sm font-extrabold text-deepblue">{money(expected, currency)}</p>
              </div>
            </div>
          </Card>

          <Card>
            <SectionTitle title="Movimientos" subtitle={`${open.movements.length} registros`} />
            {open.movements.length === 0 ? (
              <EmptyState text="Sin movimientos todavía." icon={Wallet} />
            ) : (
              <div className="divide-y divide-outline/50">
                {[...open.movements].reverse().map((m) => (
                  <div key={m.id} className="flex items-center justify-between gap-3 py-2.5">
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-ink">{m.description || 'Movimiento'}</p>
                      <p className="text-xs text-muted">{formatTimestamp(m.createdAt)}</p>
                    </div>
                    <span className={cn('shrink-0 text-sm font-extrabold', m.type === 'OUT' ? 'text-danger' : 'text-success')}>
                      {m.type === 'OUT' ? '−' : '+'}{money(m.amount, currency)}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </Card>

          <Card className="space-y-3">
            <div className="flex items-center gap-2 text-sm font-bold text-ink">
              <Lock className="h-5 w-5 text-electric" /> Cerrar caja
            </div>
            <Field label="Monto de cierre" error={error || undefined}>
              <div className="relative">
                <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-muted">$</span>
                <Input
                  value={closing}
                  onChange={(e) => { setClosing(e.target.value.replace(/[^0-9.]/g, '')); setError(''); }}
                  placeholder="0.00"
                  inputMode="decimal"
                  className="pl-8"
                />
              </div>
            </Field>
            {diff !== null && (
              <div className={cn('flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm font-bold', Math.abs(diff) < 0.01 ? 'bg-[#e2f5ee] text-[#147a55]' : diff > 0 ? 'bg-primarycontainer text-deepblue' : 'bg-[#fbe3e5] text-[#b03a42]')}>
                <span>{Math.abs(diff) < 0.01 ? 'Caja cuadrada' : diff > 0 ? 'Sobrante' : 'Faltante'}</span>
                <span>{money(Math.abs(diff), currency)}</span>
              </div>
            )}
            <Button full variant="outline" icon={<Lock className="h-4 w-4" />} onClick={handleClose}>Cerrar caja</Button>
          </Card>
        </>
      )}

      {closed.length > 0 && (
        <Card>
          <SectionTitle title="Cierres anteriores" />
          <div className="divide-y divide-outline/50">
            {closed.slice(-5).reverse().map((r) => (
              <div key={r.id} className="flex items-center justify-between py-2.5 text-sm">
                <div>
                  <p className="font-semibold text-ink">{formatTimestamp(r.closedAt ?? r.openedAt)}</p>
                  <p className="text-xs text-muted">Apertura {money(r.openingAmount, currency)}</p>
                </div>
                <p className="font-extrabold text-ink">{money(r.closingAmount ?? 0, currency)}</p>
              </div>
            ))}
          </div>
        </Card>
      )}
    </div>
  );
}
