import { useState } from 'react';
import { Bluetooth, BluetoothSearching, CheckCircle, Eye, Printer, Smartphone } from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { PrinterDevice } from '../lib/native';
import { isNative } from '../lib/native';
import { Badge, Button, Card, EmptyState, Modal, SectionTitle, cn } from '../components/ui';
import { buildTestTicket, connectPrinter, printTestTicket, scanPrinters } from '../lib/printer';

export function PrinterScreen() {
  const { data, updatePrinter, toast } = useApp();
  const [devices, setDevices] = useState<PrinterDevice[]>([]);
  const [scanning, setScanning] = useState(false);
  const [connecting, setConnecting] = useState<string | null>(null);
  const [connectedAddress, setConnectedAddress] = useState<string | null>(data.printer.address || null);
  const [testing, setTesting] = useState(false);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [previewTab, setPreviewTab] = useState<'visual' | 'texto'>('visual');
  const printer = data.printer;
  const methodLabel = printer.method === 'TEXT' ? 'Texto ESC/POS' : 'Automático · gráfico ESC/POS (recomendado)';

  async function startScan() {
    if (scanning) return;
    if (!isNative()) {
      toast('La búsqueda Bluetooth solo funciona en el APK. Aquí puedes probar el ticket con la vista previa.', 'info');
      return;
    }
    setScanning(true);
    try {
      const found = await scanPrinters();
      setDevices(found);
      if (found.length === 0) toast('No se encontraron impresoras cercanas', 'info');
    } catch (err) {
      toast(err instanceof Error ? err.message : 'No se pudo buscar impresoras', 'error');
    } finally {
      setScanning(false);
    }
  }

  async function connectTo(device: PrinterDevice) {
    if (connecting) return;
    setConnecting(device.address);
    try {
      const ok = await connectPrinter(device.address);
      if (ok) {
        setConnectedAddress(device.address);
        updatePrinter({ address: device.address, name: device.name });
        toast(`Impresora ${device.name} conectada`);
      } else {
        toast('No se pudo conectar con la impresora', 'error');
      }
    } catch (err) {
      toast(err instanceof Error ? err.message : 'No se pudo conectar', 'error');
    } finally {
      setConnecting(null);
    }
  }

  async function testPrint() {
    if (testing) return;
    setTesting(true);
    try {
      const res = await printTestTicket(data);
      toast(res.message, res.ok ? (res.simulated ? 'info' : 'success') : 'error');
    } finally {
      setTesting(false);
    }
  }

  const ticketText = buildTestTicket(data);

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-base font-extrabold tracking-tight text-ink">Impresoras</h2>
        <p className="text-xs text-muted">Térmicas Bluetooth ESC/POS de 58 mm y 80 mm</p>
      </div>

      <Card
        className={cn(
          'flex items-center gap-3',
          printer.address ? 'border-electric/40 bg-primarycontainer/50' : '',
        )}
      >
        <span className={cn('flex h-11 w-11 shrink-0 items-center justify-center rounded-xl', printer.address ? 'bg-electric text-white' : 'bg-surfacevar text-muted')}>
          {printer.address ? <CheckCircle className="h-5 w-5" /> : <Bluetooth className="h-5 w-5" />}
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-bold text-ink">
            {printer.address ? printer.name || 'Impresora vinculada' : 'Sin impresora vinculada'}
          </p>
          <p className="truncate text-xs text-muted">
            {printer.address ? printer.address : 'Busca y conecta tu impresora térmica'}
          </p>
        </div>
        {printer.address && <Badge tone="info">Vinculada</Badge>}
      </Card>

      <div className="flex gap-2">
        <Button variant="outline" className="flex-1" loading={scanning} icon={<BluetoothSearching className="h-4 w-4" />} onClick={startScan}>
          {scanning ? 'Buscando…' : 'Buscar impresoras'}
        </Button>
        <Button className="flex-1" icon={<Printer className="h-4 w-4" />} onClick={() => setPreviewOpen(true)}>
          Vista previa
        </Button>
      </div>

      {!isNative() && (
        <div className="flex items-start gap-2 rounded-2xl border border-outline/70 bg-white px-3.5 py-3 text-xs text-muted">
          <Smartphone className="mt-0.5 h-4 w-4 shrink-0 text-electric" />
          <span>
            Estás en la vista previa web (como en Cobra Pro). La búsqueda y la impresión Bluetooth se activan al instalar el APK; aquí puedes probar el ticket y simular la impresión.
          </span>
        </div>
      )}

      {devices.length > 0 && (
        <div>
          <SectionTitle title="Impresoras cercanas" />
          <div className="space-y-2">
            {devices.map((d) => (
              <Card key={d.address} className="flex items-center justify-between gap-3 p-3.5">
                <div className="min-w-0">
                  <p className="truncate text-sm font-bold text-ink">{d.name}</p>
                  <p className="truncate text-xs text-muted">{d.address}{d.bonded ? ' · emparejada' : ''}</p>
                </div>
                <Button
                  size="sm"
                  variant={connectedAddress === d.address ? 'secondary' : 'primary'}
                  loading={connecting === d.address}
                  onClick={() => connectTo(d)}
                >
                  {connectedAddress === d.address ? 'Conectada' : connecting === d.address ? 'Conectando…' : 'Conectar'}
                </Button>
              </Card>
            ))}
          </div>
        </div>
      )}

      {devices.length === 0 && isNative() && (
        <EmptyState text="Toca Buscar impresoras para encontrar tu impresora emparejada o cercana." icon={Bluetooth} />
      )}

      <Card className="space-y-4">
        <div>
          <p className="text-sm font-bold text-ink">Ancho de papel</p>
          <p className="mt-0.5 text-xs text-muted">Ajusta el logo y el ancho de las líneas del ticket.</p>
          <div className="mt-2 flex gap-2">
            {([58, 80] as const).map((mm) => (
              <button
                key={mm}
                type="button"
                onClick={() => { updatePrinter({ widthMm: mm }); toast(`Ancho de papel: ${mm} mm`); }}
                className={cn(
                  'rounded-full px-4 py-2 text-sm font-bold transition-[background-color,color,transform] duration-150 ease-out active:scale-95',
                  printer.widthMm === mm ? 'bg-electric text-white' : 'bg-surfacevar text-muted',
                )}
              >
                {mm} mm
              </button>
            ))}
          </div>
        </div>

        <div className="border-t border-outline/60 pt-4">
          <p className="text-sm font-bold text-ink">Método de impresión</p>
          <p className="mt-0.5 text-sm font-semibold text-electric">{methodLabel}</p>
          <p className="mt-1 text-xs text-muted">
            La app elige sola el método compatible: imprime el ticket completo como imagen (logo y texto) y evita que el texto salga como símbolos después del logo. No hace falta configurar codificaciones.
          </p>
          <Button
            variant="outline"
            full
            className="mt-3"
            onClick={() => {
              updatePrinter({ method: printer.method === 'TEXT' ? 'AUTO' : 'TEXT' });
              toast('Método de impresión actualizado');
            }}
          >
            {printer.method === 'TEXT' ? 'Volver al método automático (recomendado)' : 'Usar solo texto ESC/POS (si el gráfico falla)'}
          </Button>
        </div>
      </Card>

      <Button full variant="secondary" loading={testing} icon={<Printer className="h-4 w-4" />} onClick={testPrint}>
        Imprimir ticket de prueba
      </Button>

      <Modal
        open={previewOpen}
        title="Vista previa del ticket"
        onClose={() => setPreviewOpen(false)}
        wide
        footer={
          <>
            <Button variant="ghost" onClick={() => setPreviewOpen(false)}>Cerrar</Button>
            <Button loading={testing} icon={<Printer className="h-4 w-4" />} onClick={testPrint}>Imprimir ticket de prueba</Button>
          </>
        }
      >
        <div className="mb-3 flex gap-1.5 rounded-full bg-surfacevar p-1">
          {(['visual', 'texto'] as const).map((t) => (
            <button
              key={t}
              onClick={() => setPreviewTab(t)}
              className={cn(
                'flex-1 rounded-full px-3 py-1.5 text-xs font-bold transition-[background-color,color] duration-150 ease-out',
                previewTab === t ? 'bg-white text-ink shadow-sm' : 'text-muted',
              )}
            >
              {t === 'visual' ? 'Vista en papel' : 'Texto ESC/POS'}
            </button>
          ))}
        </div>
        {previewTab === 'visual' ? (
          <div className="flex flex-col items-center rounded-2xl bg-surfacevar p-4">
            <div className="w-full max-w-[300px] rounded-lg bg-white p-4 shadow-md" style={{ borderTop: '6px solid #20A675' }}>
              {data.business.logo && (
                <img src={data.business.logo} alt="Logo" className="mx-auto mb-2 h-14 w-14 object-contain" />
              )}
              <pre className="whitespace-pre-wrap break-words font-mono text-[10px] leading-[1.45] text-ink">{ticketText}</pre>
            </div>
            <p className="mt-2 flex items-center gap-1 text-[11px] text-muted">
              <Eye className="h-3 w-3" /> {printer.widthMm} mm · {printer.method === 'TEXT' ? 'Texto' : 'Gráfico'}
            </p>
          </div>
        ) : (
          <pre className="max-h-80 overflow-auto whitespace-pre rounded-xl border border-outline bg-white p-3 font-mono text-[11px] leading-[1.45] text-ink">{ticketText}</pre>
        )}
      </Modal>
    </div>
  );
}
