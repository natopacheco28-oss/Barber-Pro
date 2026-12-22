import { BadgePercent } from 'lucide-react';
import { Input, cn } from './ui';
import { cleanDecimal, type DiscountType } from '../lib/discount';

const MODES: { value: DiscountType; label: string }[] = [
  { value: 'AMOUNT', label: '$' },
  { value: 'PERCENT', label: '%' },
];

export function DiscountField({
  type,
  value,
  currency,
  onTypeChange,
  onValueChange,
  disabled,
  error,
}: {
  type: DiscountType;
  value: string;
  currency: string;
  onTypeChange: (type: DiscountType) => void;
  onValueChange: (value: string) => void;
  disabled?: boolean;
  error?: string;
}) {
  return (
    <div>
      <p className="mb-1.5 flex items-center gap-1.5 text-sm font-semibold text-ink">
        <BadgePercent className="h-4 w-4 text-electric" /> Descuento{' '}
        <span className="font-normal text-muted">(opcional)</span>
      </p>
      <div className="flex gap-2">
        <div className="flex shrink-0 rounded-xl bg-surfacevar p-1" role="group" aria-label="Tipo de descuento">
          {MODES.map((m) => (
            <button
              key={m.value}
              type="button"
              disabled={disabled}
              aria-pressed={type === m.value}
              onClick={() => onTypeChange(m.value)}
              className={cn(
                'h-10 min-w-10 rounded-lg px-3 text-sm font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95 disabled:opacity-50',
                type === m.value ? 'bg-white text-electric shadow-sm' : 'text-muted hover:text-ink',
              )}
            >
              {m.label}
            </button>
          ))}
        </div>
        <div className="relative flex-1">
          <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-sm font-bold text-muted">
            {type === 'PERCENT' ? '%' : '$'}
          </span>
          <Input
            value={value}
            onChange={(e) => onValueChange(cleanDecimal(e.target.value))}
            placeholder="0"
            inputMode="decimal"
            disabled={disabled}
            className="pl-8"
            aria-label={type === 'PERCENT' ? 'Porcentaje de descuento' : 'Monto de descuento'}
          />
        </div>
      </div>
      {error ? (
        <p className="mt-1.5 text-xs font-medium text-danger">{error}</p>
      ) : (
        <p className="mt-1.5 text-xs text-muted">
          {type === 'PERCENT'
            ? 'Escribe el porcentaje a descontar (1 a 100).'
            : `Escribe cuánto quieres descontar en ${currency}.`}
        </p>
      )}
    </div>
  );
}
