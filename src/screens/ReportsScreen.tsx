import { useMemo, useState } from 'react';
import { BarChart3 } from 'lucide-react';
import { useApp } from '../store/AppContext';
import { Badge, Card, EmptyState, ProgressBar, SectionTitle, cn } from '../components/ui';
import { formatDateShort, money, todayISO, addDaysISO } from '../lib/format';

type Period = 'day' | 'week' | 'month';

const PERIODS: { value: Period; label: string }[] = [
  { value: 'day', label: 'Hoy' },
  { value: 'week', label: '7 días' },
  { value: 'month', label: '30 días' },
];

export function ReportsScreen() {
  const { data } = useApp();
  const [period, setPeriod] = useState<Period>('week');
  const currency = data.business.currency;

  const fromTs = useMemo(() => {
    const now = new Date();
    if (period === 'day') {
      now.setHours(0, 0, 0, 0);
      return now.getTime();
    }
    const days = period === 'week' ? 7 : 30;
    now.setDate(now.getDate() - (days - 1));
    now.setHours(0, 0, 0, 0);
    return now.getTime();
  }, [period]);

  const sales = useMemo(() => data.sales.filter((s) => s.createdAt >= fromTs), [data.sales, fromTs]);
  const total = sales.reduce((s, x) => s + x.total, 0);
  const avg = sales.length ? total / sales.length : 0;

  const byBarber = useMemo(() => {
    const map = new Map<string, { name: string; total: number; count: number }>();
    for (const s of sales) {
      const key = s.barberId ?? '__none__';
      const entry = map.get(key) ?? { name: s.barberName || 'Sin barbero', total: 0, count: 0 };
      entry.total += s.total;
      entry.count += 1;
      map.set(key, entry);
    }
    return [...map.values()].sort((a, b) => b.total - a.total);
  }, [sales]);

  const byConcept = useMemo(() => {
    const map = new Map<string, { name: string; total: number; count: number }>();
    for (const s of sales) {
      const name = s.items.join(', ') || 'Venta';
      const entry = map.get(name) ?? { name, total: 0, count: 0 };
      entry.total += s.total;
      entry.count += 1;
      map.set(name, entry);
    }
    return [...map.values()].sort((a, b) => b.total - a.total).slice(0, 5);
  }, [sales]);

  const daily = useMemo(() => {
    const days = period === 'day' ? 1 : period === 'week' ? 7 : 30;
    const list: { date: string; label: string; total: number }[] = [];
    const end = todayISO();
    for (let i = days - 1; i >= 0; i -= 1) {
      const iso = addDaysISO(end, -i);
      const sum = data.sales
        .filter((s) => todayISO(new Date(s.createdAt)) === iso)
        .reduce((acc, s) => acc + s.total, 0);
      list.push({ date: iso, label: formatDateShort(iso), total: sum });
    }
    return list;
  }, [data.sales, period]);

  const maxDaily = Math.max(1, ...daily.map((d) => d.total));

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-base font-extrabold tracking-tight text-ink">Reportes</h2>
          <p className="text-xs text-muted">Resumen de ventas y rendimiento</p>
        </div>
        <div className="flex gap-1.5 rounded-full bg-surfacevar p-1">
          {PERIODS.map((p) => (
            <button
              key={p.value}
              onClick={() => setPeriod(p.value)}
              className={cn(
                'rounded-full px-3 py-1.5 text-xs font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                period === p.value ? 'bg-electric text-white' : 'text-muted hover:text-ink',
              )}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-3 gap-2.5">
        <Card className="p-3">
          <p className="text-[11px] font-semibold uppercase tracking-wide text-muted">Ventas</p>
          <p className="mt-0.5 text-xl font-extrabold text-ink">{sales.length}</p>
        </Card>
        <Card className="p-3">
          <p className="text-[11px] font-semibold uppercase tracking-wide text-muted">Ingresos</p>
          <p className="mt-0.5 truncate text-xl font-extrabold text-electric">{money(total, currency)}</p>
        </Card>
        <Card className="p-3">
          <p className="text-[11px] font-semibold uppercase tracking-wide text-muted">Promedio</p>
          <p className="mt-0.5 truncate text-xl font-extrabold text-ink">{money(avg, currency)}</p>
        </Card>
      </div>

      <Card>
        <SectionTitle title="Ventas por día" />
        {sales.length === 0 ? (
          <EmptyState text="Sin ventas en este periodo." icon={BarChart3} />
        ) : (
          <div className="flex items-end gap-2 overflow-x-auto pb-1">
            {daily.map((d) => (
              <div key={d.date} className="flex min-w-[44px] flex-1 flex-col items-center gap-1.5">
                <span className="text-[10px] font-semibold text-muted">{d.total > 0 ? money(d.total, currency).replace(/\.00$/, '') : '—'}</span>
                <div className="flex h-28 w-full items-end justify-center">
                  <div
                    className="w-full max-w-[34px] rounded-t-lg bg-electric"
                    style={{ height: `${Math.max(d.total > 0 ? 8 : 2, (d.total / maxDaily) * 100)}%` }}
                  />
                </div>
                <span className="truncate text-[10px] text-muted">{d.label}</span>
              </div>
            ))}
          </div>
        )}
      </Card>

      <div className="grid gap-4 sm:grid-cols-2">
        <Card>
          <SectionTitle title="Por barbero" />
          {byBarber.length === 0 ? (
            <p className="text-sm text-muted">Sin datos.</p>
          ) : (
            <div className="space-y-3">
              {byBarber.map((b) => (
                <div key={b.name}>
                  <div className="mb-1 flex items-center justify-between gap-2 text-sm">
                    <span className="truncate font-semibold text-ink">{b.name}</span>
                    <span className="shrink-0 font-bold text-ink">{money(b.total, currency)}</span>
                  </div>
                  <ProgressBar value={total > 0 ? (b.total / total) * 100 : 0} />
                  <p className="mt-1 text-[11px] text-muted">{b.count} ventas</p>
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card>
          <SectionTitle title="Conceptos con más ingresos" />
          {byConcept.length === 0 ? (
            <p className="text-sm text-muted">Sin datos.</p>
          ) : (
            <div className="divide-y divide-outline/50">
              {byConcept.map((c, i) => (
                <div key={c.name} className="flex items-center justify-between gap-3 py-2.5">
                  <div className="flex min-w-0 items-center gap-2">
                    <Badge tone={i === 0 ? 'gold' : 'neutral'}>{i + 1}</Badge>
                    <span className="truncate text-sm font-semibold text-ink">{c.name}</span>
                  </div>
                  <div className="shrink-0 text-right">
                    <p className="text-sm font-bold text-ink">{money(c.total, currency)}</p>
                    <p className="text-[11px] text-muted">{c.count} ventas</p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
