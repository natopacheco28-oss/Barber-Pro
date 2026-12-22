export type DiscountType = 'AMOUNT' | 'PERCENT';

export function roundMoney(value: number): number {
  return Math.round((Number.isFinite(value) ? value : 0) * 100) / 100;
}

/** Deja solo números y un punto decimal. */
export function cleanDecimal(raw: string): string {
  const filtered = raw.replace(/[^0-9.]/g, '');
  const first = filtered.indexOf('.');
  if (first < 0) return filtered;
  return filtered.slice(0, first + 1) + filtered.slice(first + 1).replace(/\./g, '');
}

/** Monto del descuento en dinero según el tipo elegido (monto o porcentaje). */
export function discountAmount(base: number, type: DiscountType, value: number): number {
  if (!Number.isFinite(base) || base <= 0 || !Number.isFinite(value) || value <= 0) return 0;
  if (type === 'PERCENT') return roundMoney((base * Math.min(100, value)) / 100);
  return roundMoney(Math.min(base, value));
}

/** Valida lo escrito en el descuento y devuelve el mensaje de error si existe. */
export function discountError(base: number, type: DiscountType, rawValue: string): string | undefined {
  const value = Number(rawValue);
  if (!rawValue.trim() || !Number.isFinite(value) || value <= 0) return undefined;
  if (type === 'PERCENT' && value > 100) return 'El porcentaje no puede ser mayor a 100';
  if (type === 'AMOUNT' && base > 0 && value > base) return 'El descuento no puede ser mayor al monto';
  return undefined;
}
