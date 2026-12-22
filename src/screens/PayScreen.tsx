import { useMemo, useState } from 'react';
import { CheckCircle, History, Printer, Receipt, RotateCcw, Wallet } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Sale } from '../lib/types';
import { Badge, Button, Card, EmptyState, Field, Input, Modal, SectionTitle, cn } from '../components/ui';
import { DiscountField } from '../components/DiscountField';
import { formatTimestamp, money } from '../lib/format';
import { buildSaleReceipt, printSaleReceipt } from '../lib/printer';
import { isNative } from '../lib/native';
import { cleanDecimal, discountAmount, discountError, roundMoney, type DiscountType } from '../lib/discount';

export function PayScreen() {
  const { data, paySale, toast } = useApp();
  const [concept, setConcept] = useState('');
  const [total, setTotal] = useState('');
  const [discountType, setDiscountType] = useState<DiscountType>('AMOUNT');
  const [discount, setDiscount] = useState('');
  const [method, setMethod] = useState('Efectivo');
  const [received, setReceived] = useState('');
  const [barberId, setBarberId] = useState<string | null>(null);
  const [clientId, setClientId] = useState<string | null>(null);
  const [processing, setProcessing] = useState(false);
  const [result, setResult] = useState<Sale | null>(null);
  const [printStatus, setPrintStatus] = useState<'idle' | 'printing' | 'ok' | 'error'>('idle');
  const [printMsg, setPrintMsg] = useState('');
  const [historyOpen, setHistoryOpen] = useState(false);
  const [reprinting, setReprinting] = useState<string | null>(null);
  const [error, setError] = useState('');
  const currency = data.business.currency;

  const baseNum = roundMoney(Number(total) || 0);
  const discountValue = discountAmount(baseNum, discountType, Number(discount) || 0);
  const totalNum = roundMoney(Math.max(0, baseNum - discountValue));
  const discountErr = discountError(baseNum, discountType, discount);
  const receivedNum = received.trim() ? Number(received) : null;
  const receivedIsShort = receivedNum !== null && receivedNum < totalNum;
  const change = receivedNum !== null ? roundMoney(Math.max(0, receivedNum - totalNum)) : 0;
  const activeBarbers = data.barbers.filter((b) => b.isActive);
  const sortedClients = useMemo(
    () => [...data.clients].sort((a, b) => a.fullName.localeCompare(b.fullName)),
    [data.clients],
  );

  function resetForm() {
    setConcept('');
    setTotal('');
    setDiscountType('AMOUNT');
    setDiscount('');
    setReceived('');
    setMethod('Efectivo');
    setBarberId(null);
    setClientId(null);
    setError('');
  }

  function closeResult() {
    // Cerrar el resultado limpia el formulario para evitar cobrar dos veces la misma venta.
    setResult(null);
    resetForm();
    setPrintStatus('idle');
    setPrintMsg('');
  }

  async function doPrint(sale: Sale) {
    setPrintStatus('printing');
    setPrintMsg('');
    try {
      const res = await printSaleReceipt(data, sale);
      setPrintStatus(res.ok ? 'ok' : 'error');
      setPrintMsg(res.message);
    } catch {
      setPrintStatus('error');
      setPrintMsg('No se pudo imprimir la nota');
    }
  }

  async function submit() {
    if (processing) return;
    setError('');
    if (baseNum <= 0) {
      setError('El monto debe ser mayor a 0');
      return;
    }
    if (!concept.trim()) {
      setError('Escribe el concepto del cobro');
      return;
    }
    if (discountErr) {
      setError(discountErr);
      return;
    }
    if (totalNum <= 0) {
      setError('El total a cobrar debe ser mayor a 0');
      return;
    }
    if (method === 'Efectivo' && received.trim() && receivedIsShort) {
      setError(`El importe recibido no alcanza para cubrir ${money(totalNum, currency)}`);
      return;
    }
    setProcessing(true);
    try {
      const sale = paySale({
        concept,
        total: baseNum,
        discount: discountValue,
        method,
        received: method === 'Efectivo' && receivedNum !== null ? receivedNum : undefined,
        change: method === 'Efectivo' && receivedNum !== null ? change : undefined,
        clientId,
        barberId,
      });
      setResult(sale);
      // Primero el cobro queda guardado; la impresión nunca duplica el movimiento.
      void doPrint(sale);
    } catch {
      setError('No se pudo registrar el cobro');
    } finally {
      setProcessing(false);
    }
  }

  async function reprintHistory(sale: Sale) {
    if (reprinting) return;
    setReprinting(sale.id);
    try {
      const res = await printSaleReceipt(data, sale);
      toast(res.message, res.ok ? (res.simulated ? 'info' : 'success') : 'error');
    } finally {
      setReprinting(null);
    }
  }

  const statusMsg =
    printStatus === 'printing'
      ? 'Enviando nota a la impresora…'
      : printStatus === 'ok'
        ? isNative()
          ? 'Nota de venta enviada a la impresora.'
          : 'Nota lista. En la vista previa web la impresión se simuló; en el APK se envía a la impresora Bluetooth.'
        : printStatus === 'error'
          ? `El cobro quedó registrado, pero no se pudo imprimir la nota. ${printMsg ? `(${printMsg})` : ''} Revisa la impresora y reimprime; no se volverá a cobrar.`
          : '';

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <SectionTitle title="Cobrar" subtitle="Sin barbero obligatorio" />
        <Button size="sm" variant="outline" icon={<History className="h-4 w-4" />} onClick={() => setHistoryOpen(true)}>
          Ventas ({data.sales.length})
        </Button>
      </div>

      <Card className="space-y-4">
        <Field label="Concepto" required>
          <div className="relative">
            <Receipt className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
            <Input
              value={concept}
              onChange={(e) => { setConcept(e.target.value); setError(''); }}
              placeholder="Ej. Corte clásico"
              className="pl-10"
            />
          </div>
        </Field>

        <Field label="Cliente (opcional)">
          <select
            value={clientId ?? ''}
            onChange={(e) => setClientId(e.target.value || null)}
            className="w-full appearance-none rounded-xl border border-outline bg-white px-3.5 py-2.5 text-base text-ink outline-none transition-[border-color,box-shadow] duration-150 ease-out focus:border-electric focus:ring-2 focus:ring-electric/20"
          >
            <option value="">Público general</option>
            {sortedClients.map((c) => (
              <option key={c.id} value={c.id}>{c.fullName}</option>
            ))}
          </select>
        </Field>

        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">
            Barbero <span className="font-normal text-muted">(opcional)</span>
          </p>
          {activeBarbers.length === 0 ? (
            <p className="text-xs text-muted">No hay barberos activos. Puedes cobrar sin seleccionar uno.</p>
          ) : (
            <>
              <div className="flex flex-wrap gap-2">
                {activeBarbers.map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setBarberId((prev) => (prev === b.id ? null : b.id))}
                    className={cn(
                      'rounded-full px-3.5 py-2 text-sm font-semibold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                      barberId === b.id ? 'bg-electric text-white' : 'bg-surfacevar text-muted hover:text-ink',
                    )}
                  >
                    {b.name}
                  </button>
                ))}
              </div>
              <p className="mt-1.5 text-xs text-muted">Toca de nuevo para quitar el barbero.</p>
            </>
          )}
        </div>

        <Field label="Monto del cobro (antes del descuento)" required>
          <div className="relative">
            <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-base font-bold text-muted">$</span>
            <Input
              value={total}
              onChange={(e) => { setTotal(cleanDecimal(e.target.value)); setError(''); }}
              placeholder="0.00"
              inputMode="decimal"
              className="pl-8 text-lg font-bold"
            />
          </div>
        </Field>

        <DiscountField
          type={discountType}
          value={discount}
          currency={currency}
          error={discountErr}
          onTypeChange={(t) => { setDiscountType(t); setError(''); }}
          onValueChange={(v) => { setDiscount(v); setError(''); }}
        />

        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">Método de pago</p>
          <div className="flex flex-wrap gap-2">
            {['Efectivo', 'Transferencia', 'Tarjeta'].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => { setMethod(m); setError(''); }}
                className={cn(
                  'rounded-full px-3.5 py-2 text-sm font-semibold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                  method === m ? 'bg-electric text-white' : 'bg-surfacevar text-muted hover:text-ink',
                )}
              >
                {m}
              </button>
            ))}
          </div>
        </div>

        {method === 'Efectivo' && (
          <div>
            <Field
              label="Importe recibido (opcional)"
              error={receivedIsShort ? `No alcanza para cubrir ${money(totalNum, currency)}` : undefined}
              hint={!received.trim() ? 'Escríbelo para calcular el cambio.' : undefined}
            >
              <div className="relative">
                <Wallet className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
                <Input
                  value={received}
                  onChange={(e) => { setReceived(cleanDecimal(e.target.value)); setError(''); }}
                  placeholder="0.00"
                  inputMode="decimal"
                  className="pl-10"
                />
              </div>
            </Field>
          </div>
        )}

        <div className="space-y-1.5 rounded-2xl bg-primarycontainer px-4 py-3">
          {discountValue > 0 && (
            <>
              <div className="flex items-center justify-between text-sm font-semibold text-deepblue/80">
                <span>Subtotal</span>
                <span>{money(baseNum, currency)}</span>
              </div>
              <div className="flex items-center justify-between text-sm font-semibold text-[#147a55]">
                <span>Descuento{discountType === 'PERCENT' && Number(discount) > 0 ? ` (${Number(discount)}%)` : ''}</span>
                <span>−{money(discountValue, currency)}</span>
              </div>
            </>
          )}
          <div className={cn('flex items-center justify-between', discountValue > 0 && 'border-t border-deepblue/10 pt-1.5')}>
            <span className="text-sm font-semibold text-deepblue">Total a cobrar</span>
            <span className="text-2xl font-extrabold text-electric">{money(totalNum, currency)}</span>
          </div>
          {method === 'Efectivo' && received.trim() && receivedNum !== null && !receivedIsShort && (
            <>
              <div className="flex items-center justify-between border-t border-deepblue/10 pt-1.5 text-sm font-semibold text-deepblue/80">
                <span>Recibido</span>
                <span>{money(receivedNum, currency)}</span>
              </div>
              <div className="flex items-center justify-between text-sm font-bold text-[#147a55]">
                <span>Cambio a dar</span>
                <span>{money(change, currency)}</span>
              </div>
            </>
          )}
        </div>

        {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}

        <Button
          full
          size="lg"
          loading={processing}
          disabled={baseNum <= 0 || !concept.trim() || totalNum <= 0 || !!discountErr}
          icon={<CheckCircle className="h-5 w-5" />}
          onClick={submit}
        >
          {processing ? 'Registrando…' : 'Cobrar e imprimir nota'}
        </Button>
      </Card>

      <Modal
        open={!!result}
        title="Cobro registrado"
        onClose={closeResult}
        wide
        footer={
          <>
            <Button
              variant="outline"
              icon={<RotateCcw className="h-4 w-4" />}
              disabled={printStatus === 'printing' || !result}
              onClick={() => result && void doPrint(result)}
            >
              Reimprimir nota
            </Button>
            <Button onClick={closeResult}>Nueva venta</Button>
          </>
        }
      >
        {result && (
          <div className="space-y-4">
            <div className="flex items-center justify-between gap-3 rounded-2xl bg-[#e2f5ee] px-4 py-3">
              <div className="min-w-0">
                <p className="truncate text-sm font-bold text-[#147a55]">Folio {result.folio}</p>
                <p className="truncate text-xs text-[#147a55]/80">
                  {result.barberName ? `Barbero: ${result.barberName}` : 'Sin barbero'}
                </p>
              </div>
              <p className="shrink-0 text-xl font-extrabold text-success">{money(result.total, currency)}</p>
            </div>

            {((result.discount ?? 0) > 0 || (result.method === 'Efectivo' && result.received != null)) && (
              <p className="rounded-xl bg-lightbg px-3 py-2 text-xs font-semibold text-muted">
                {(result.discount ?? 0) > 0 && (
                  <>Subtotal {money(result.subtotal, currency)} · Descuento −{money(result.discount ?? 0, currency)}</>
                )}
                {result.method === 'Efectivo' && result.received != null && (
                  <>
                    {(result.discount ?? 0) > 0 ? ' · ' : ''}
                    Recibido {money(result.received, currency)} · Cambio a dar {money(result.change ?? 0, currency)}
                  </>
                )}
              </p>
            )}

            <div
              className={cn(
                'flex items-start gap-2 rounded-xl px-3 py-2.5 text-sm',
                printStatus === 'error' ? 'bg-[#fbe3e5] text-[#b03a42]' : printStatus === 'ok' ? 'bg-primarycontainer text-deepblue' : 'bg-surfacevar text-muted',
              )}
            >
              <Printer className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{statusMsg}</span>
            </div>

            <div>
              <p className="mb-1.5 text-xs font-semibold uppercase tracking-wide text-muted">Vista previa de la nota</p>
              <pre className="max-h-72 overflow-auto whitespace-pre rounded-xl border border-outline bg-white p-3 font-mono text-[11px] leading-[1.45] text-ink">
                {buildSaleReceipt(data, result)}
              </pre>
            </div>
          </div>
        )}
      </Modal>

      <Modal open={historyOpen} title="Historial de ventas" onClose={() => setHistoryOpen(false)} wide>
        {data.sales.length === 0 ? (
          <EmptyState text="Todavía no hay ventas registradas." icon={Receipt} />
        ) : (
          <div className="space-y-2.5">
            {data.sales.map((s) => (
              <div key={s.id} className="rounded-2xl border border-outline/60 bg-white p-3.5">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-ink">{s.folio}</p>
                    <p className="truncate text-sm text-muted">{s.items.join(', ')}</p>
                    <p className="mt-0.5 text-xs text-muted">
                      {formatTimestamp(s.createdAt)} · {s.method}
                      {s.barberName ? ` · ${s.barberName}` : ''}
                    </p>
                    {(s.discount ?? 0) > 0 && (
                      <p className="mt-0.5 text-xs font-semibold text-[#147a55]">
                        Subtotal {money(s.subtotal, currency)} · Descuento −{money(s.discount ?? 0, currency)}
                      </p>
                    )}
                  </div>
                  <div className="flex shrink-0 flex-col items-end gap-1.5">
                    <span className="text-base font-extrabold text-ink">{money(s.total, currency)}</span>
                    <Badge tone="success">Cobrada</Badge>
                  </div>
                </div>
                <div className="mt-2 flex justify-end">
                  <Button
                    size="sm"
                    variant="outline"
                    loading={reprinting === s.id}
                    icon={<Printer className="h-4 w-4" />}
                    onClick={() => reprintHistory(s)}
                  >
                    Reimprimir nota
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
