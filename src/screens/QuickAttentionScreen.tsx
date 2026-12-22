import { useState } from 'react';
import { Check, ChevronDown, Printer, RotateCcw, Search, User, Wallet, X, Zap } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { Sale } from '../lib/types';
import { Button, Card, Field, Input, Modal, SectionTitle, cn } from '../components/ui';
import { DiscountField } from '../components/DiscountField';
import { money } from '../lib/format';
import { buildSaleReceipt, printSaleReceipt } from '../lib/printer';
import { isNative } from '../lib/native';
import { cleanDecimal, discountAmount, discountError, roundMoney, type DiscountType } from '../lib/discount';

export function QuickAttentionScreen() {
  const { data, quickAttention } = useApp();
  const [searchQuery, setSearchQuery] = useState('');
  const [clientId, setClientId] = useState<string | null>(null);
  const [walkIn, setWalkIn] = useState(false);
  const [walkInName, setWalkInName] = useState('');
  const [serviceIds, setServiceIds] = useState<string[]>([]);
  const [servicesOpen, setServicesOpen] = useState(false);
  const [barberId, setBarberId] = useState<string | null>(null);
  const [method, setMethod] = useState('Efectivo');
  const [received, setReceived] = useState('');
  const [discountType, setDiscountType] = useState<DiscountType>('AMOUNT');
  const [discount, setDiscount] = useState('');
  const [processing, setProcessing] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState<Sale | null>(null);
  const [printStatus, setPrintStatus] = useState<'idle' | 'printing' | 'ok' | 'error'>('idle');
  const [printMsg, setPrintMsg] = useState('');
  const currency = data.business.currency;

  const activeServices = data.services.filter((s) => s.isActive);
  const activeBarbers = data.barbers.filter((b) => b.isActive);
  const selectedClient = clientId ? data.clients.find((c) => c.id === clientId) : null;
  const query = searchQuery.trim().toLowerCase();
  const suggestions =
    !selectedClient && !walkIn && query.length >= 2
      ? data.clients
          .filter((c) => c.fullName.toLowerCase().includes(query) || c.phone.includes(query))
          .slice(0, 5)
      : [];

  const selectedServices = activeServices.filter((s) => serviceIds.includes(s.id));
  const baseNum = roundMoney(selectedServices.reduce((sum, s) => sum + s.price, 0));
  const discountValue = discountAmount(baseNum, discountType, Number(discount) || 0);
  const totalNum = roundMoney(Math.max(0, baseNum - discountValue));
  const discountErr = discountError(baseNum, discountType, discount);
  const duration = selectedServices.reduce(
    (sum, s) => sum + (s.durationMinutes > 0 ? s.durationMinutes : data.business.defaultDuration),
    0,
  );
  const receivedNum = received.trim() ? Number(received) : null;
  const receivedIsShort = receivedNum !== null && receivedNum < totalNum;
  const change = receivedNum !== null ? roundMoney(Math.max(0, receivedNum - totalNum)) : 0;

  function toggleService(id: string) {
    setServiceIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
    setError('');
  }

  function resetForm() {
    setSearchQuery('');
    setClientId(null);
    setWalkIn(false);
    setWalkInName('');
    setServiceIds([]);
    setServicesOpen(false);
    setBarberId(null);
    setMethod('Efectivo');
    setReceived('');
    setDiscountType('AMOUNT');
    setDiscount('');
    setError('');
  }

  function closeResult() {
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
    if (!walkIn && !selectedClient) {
      setError('Elige un cliente de las sugerencias o activa «Cliente no registrado»');
      return;
    }
    if (selectedServices.length === 0) {
      setError('Selecciona al menos un servicio');
      return;
    }
    if (baseNum <= 0) {
      setError('El monto debe ser mayor a 0');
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
      const { sale } = quickAttention({
        clientId,
        walkIn,
        walkInName,
        serviceIds,
        barberId,
        method,
        discount: discountValue,
        received: method === 'Efectivo' && receivedNum !== null ? receivedNum : undefined,
        change: method === 'Efectivo' && receivedNum !== null ? change : undefined,
      });
      resetForm();
      setResult(sale);
      // Primero el cobro queda guardado; la impresión nunca duplica el movimiento.
      void doPrint(sale);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo registrar la atención');
    } finally {
      setProcessing(false);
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
          ? `La atención quedó registrada, pero no se pudo imprimir la nota. ${printMsg ? `(${printMsg})` : ''} Revisa la impresora y reimprime; no se volverá a cobrar.`
          : '';

  return (
    <div className="space-y-4">
      <SectionTitle title="Atención rápida" subtitle="Cliente, servicios y cobro en una sola pantalla" />

      <Card className="space-y-4">
        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">
            Cliente <span className="font-normal text-muted">(registrado)</span>
          </p>
          {walkIn ? (
            <>
              <Input
                value={walkInName}
                onChange={(e) => { setWalkInName(e.target.value); setError(''); }}
                placeholder="Nombre (opcional)"
                autoCapitalize="words"
              />
              <p className="mt-1.5 text-xs text-muted">Se cobra como público general, sin registrar cita.</p>
            </>
          ) : (
            <>
              <div className="relative">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
                <Input
                  value={selectedClient?.fullName ?? searchQuery}
                  onChange={(e) => {
                    setSearchQuery(e.target.value);
                    setClientId(null);
                    setError('');
                  }}
                  placeholder="Escribe el nombre o teléfono"
                  className="pl-10 pr-9"
                  autoCapitalize="words"
                />
                {selectedClient && (
                  <button
                    type="button"
                    aria-label="Quitar cliente"
                    onClick={() => { setClientId(null); setSearchQuery(''); }}
                    className="absolute right-2 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-lg text-muted active:scale-95"
                  >
                    <X className="h-4 w-4" />
                  </button>
                )}
              </div>
              <p className="mt-1.5 text-xs text-muted">
                {selectedClient
                  ? `Cliente registrado: ${selectedClient.fullName}`
                  : 'Las coincidencias aparecen mientras escribes.'}
              </p>
              {suggestions.length > 0 && (
                <div className="mt-2 overflow-hidden rounded-xl border border-outline bg-white">
                  {suggestions.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      onClick={() => {
                        setClientId(c.id);
                        setSearchQuery(c.fullName);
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
            </>
          )}
        </div>

        <div className="flex items-center justify-between gap-3 rounded-xl bg-lightbg px-3.5 py-2.5">
          <div className="min-w-0">
            <p className="text-sm font-semibold text-ink">Cliente no registrado</p>
            <p className="text-xs text-muted">Cobra sin darlo de alta</p>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={walkIn}
            aria-label="Cliente no registrado"
            onClick={() => {
              const next = !walkIn;
              setWalkIn(next);
              if (next) {
                setClientId(null);
                setSearchQuery('');
              } else {
                setWalkInName('');
              }
              setError('');
            }}
            className={cn(
              'relative h-7 w-12 shrink-0 rounded-full transition-colors duration-150',
              walkIn ? 'bg-electric' : 'bg-outline',
            )}
          >
            <span
              className={cn(
                'absolute top-1 h-5 w-5 rounded-full bg-white shadow transition-transform duration-150 ease-out',
                walkIn ? 'translate-x-6' : 'translate-x-1',
              )}
            />
          </button>
        </div>
      </Card>

      <Card className="space-y-4">
        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">Servicios <span className="text-danger">*</span></p>
          {activeServices.length === 0 ? (
            <p className="text-xs text-muted">No hay servicios activos. Créalos en Servicios.</p>
          ) : (
            <div className="space-y-2">
              <button
                type="button"
                onClick={() => setServicesOpen((v) => !v)}
                aria-expanded={servicesOpen}
                aria-controls="servicios-lista"
                className="flex w-full items-center justify-between gap-3 rounded-xl border border-outline bg-white px-3.5 py-3 text-left transition-[border-color,background-color,transform] duration-150 ease-out hover:bg-lightbg active:scale-[0.99] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-electric/50"
              >
                <span className="min-w-0">
                  <span className={cn('block truncate text-sm font-semibold', selectedServices.length > 0 ? 'text-ink' : 'text-muted')}>
                    {selectedServices.length > 0
                      ? `${selectedServices.length} ${selectedServices.length === 1 ? 'servicio' : 'servicios'} · ${money(baseNum, currency)}`
                      : 'Elegir servicio'}
                  </span>
                  <span className="block text-xs text-muted">Toca para abrir la lista</span>
                </span>
                <ChevronDown
                  className={cn('h-4 w-4 shrink-0 text-muted transition-transform duration-200 ease-out', servicesOpen && 'rotate-180')}
                />
              </button>

              {servicesOpen && (
                <div id="servicios-lista" className="overflow-hidden rounded-xl border border-outline bg-white shadow-sm">
                  <div className="max-h-64 overflow-y-auto">
                    {activeServices.map((s) => {
                      const on = serviceIds.includes(s.id);
                      return (
                        <button
                          key={s.id}
                          type="button"
                          onClick={() => toggleService(s.id)}
                          aria-pressed={on}
                          className="flex w-full items-center gap-2.5 border-b border-outline/50 px-3 py-2.5 text-left last:border-b-0 hover:bg-lightbg"
                        >
                          <span
                            className={cn(
                              'flex h-5 w-5 shrink-0 items-center justify-center rounded-md border transition-colors duration-150',
                              on ? 'border-electric bg-electric text-white' : 'border-outline text-transparent',
                            )}
                          >
                            <Check className="h-3.5 w-3.5" />
                          </span>
                          <span className="min-w-0 flex-1">
                            <span className="block truncate text-sm font-semibold text-ink">{s.name}</span>
                            <span className="block text-xs text-muted">
                              {s.durationMinutes || data.business.defaultDuration} min
                            </span>
                          </span>
                          <span className="shrink-0 text-sm font-bold text-electric">{money(s.price, currency)}</span>
                        </button>
                      );
                    })}
                  </div>
                  <div className="border-t border-outline/60 p-2">
                    <Button size="sm" full variant="secondary" onClick={() => setServicesOpen(false)}>
                      Listo
                    </Button>
                  </div>
                </div>
              )}

              {selectedServices.length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {selectedServices.map((s) => (
                    <span
                      key={s.id}
                      className="inline-flex items-center gap-1 rounded-full bg-primarycontainer py-1 pl-2.5 pr-1 text-xs font-semibold text-deepblue"
                    >
                      {s.name}
                      <button
                        type="button"
                        aria-label={`Quitar ${s.name}`}
                        onClick={() => toggleService(s.id)}
                        className="flex h-6 w-6 items-center justify-center rounded-full transition-transform duration-150 ease-out active:scale-90"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    </span>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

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
                    aria-pressed={barberId === b.id}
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

        {selectedServices.length > 0 && (
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted">
            <span className="flex items-center gap-1">
              <User className="h-3.5 w-3.5" /> {duration || data.business.defaultDuration} min
            </span>
            <span>{selectedServices.map((s) => s.name).join(', ')}</span>
          </div>
        )}
      </Card>

      <Card className="space-y-4">
        <div>
          <p className="mb-1.5 text-sm font-semibold text-ink">Método de pago</p>
          <div className="flex flex-wrap gap-2">
            {['Efectivo', 'Transferencia', 'Tarjeta'].map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => { setMethod(m); setError(''); }}
                aria-pressed={method === m}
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

        <DiscountField
          type={discountType}
          value={discount}
          currency={currency}
          error={discountErr}
          onTypeChange={(t) => { setDiscountType(t); setError(''); }}
          onValueChange={(v) => { setDiscount(v); setError(''); }}
        />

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
          disabled={selectedServices.length === 0 || baseNum <= 0 || totalNum <= 0 || !!discountErr}
          icon={<Zap className="h-5 w-5" />}
          onClick={submit}
        >
          {processing ? 'Registrando…' : 'Confirmar atención y cobrar'}
        </Button>
      </Card>

      <Modal
        open={!!result}
        title="Atención registrada"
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
            <Button onClick={closeResult}>Nueva atención</Button>
          </>
        }
      >
        {result && (
          <div className="space-y-4">
            <div className="flex items-center justify-between gap-3 rounded-2xl bg-[#e2f5ee] px-4 py-3">
              <div className="min-w-0">
                <p className="truncate text-sm font-bold text-[#147a55]">Folio {result.folio}</p>
                <p className="truncate text-xs text-[#147a55]/80">
                  {result.clientName || 'Público general'}
                  {result.barberName ? ` · ${result.barberName}` : ''}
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

            {result.pointsEarned > 0 && (
              <p className="rounded-xl bg-[#f0e9fe] px-3 py-2 text-xs font-semibold text-[#6d3fc4]">
                +{result.pointsEarned} puntos de fidelidad
              </p>
            )}

            <div
              className={cn(
                'flex items-start gap-2 rounded-xl px-3 py-2.5 text-sm',
                printStatus === 'error'
                  ? 'bg-[#fbe3e5] text-[#b03a42]'
                  : printStatus === 'ok'
                    ? 'bg-primarycontainer text-deepblue'
                    : 'bg-surfacevar text-muted',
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
    </div>
  );
}
