import { useRef, useState } from 'react';
import {
  Bell,
  Download,
  FileUp,
  ImagePlus,
  KeyRound,
  Lock,
  LogOut,
  PlusCircle,
  Printer,
  RefreshCcw,
  Save,
  ShieldAlert,
  Trash2,
} from 'lucide-react';
import { useApp } from '../store/AppContext';
import type { View } from '../lib/nav';
import { Button, Card, Field, Input, Modal, SectionTitle } from '../components/ui';
import { exportBackup, readBackupFile } from '../lib/backup';
import type { AppData } from '../lib/types';
import { formatTime12, parseTimeInput } from '../lib/format';

/** Lee la imagen y la reduce a 320 px para que quepa en el respaldo local. */
function readLogo(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('No se pudo leer la imagen'));
    reader.onload = () => {
      const src = typeof reader.result === 'string' ? reader.result : '';
      if (!src) {
        reject(new Error('No se pudo leer la imagen'));
        return;
      }
      const img = new Image();
      img.onerror = () => reject(new Error('No se pudo leer la imagen'));
      img.onload = () => {
        try {
          const scale = Math.min(1, 320 / Math.max(img.width, img.height));
          const w = Math.max(1, Math.round(img.width * scale));
          const h = Math.max(1, Math.round(img.height * scale));
          const canvas = document.createElement('canvas');
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            resolve(src);
            return;
          }
          ctx.drawImage(img, 0, 0, w, h);
          resolve(canvas.toDataURL('image/png'));
        } catch {
          resolve(src);
        }
      };
      img.src = src;
    };
    reader.readAsDataURL(file);
  });
}

export function SettingsScreen({ onOpen }: { onOpen: (view: View) => void }) {
  const {
    data,
    updateBusiness,
    toast,
    verifyMaster,
    changeCredentials,
    factoryReset,
    addDemo,
    replaceData,
    logout,
  } = useApp();
  const b = data.business;
  const [name, setName] = useState(b.name);
  const [address, setAddress] = useState(b.address);
  const [phone, setPhone] = useState(b.phone);
  const [whatsapp, setWhatsapp] = useState(b.whatsapp);
  const [email, setEmail] = useState(b.email);
  const [currency, setCurrency] = useState(b.currency);
  const [taxRate, setTaxRate] = useState(String(b.taxRate));
  const [defaultDuration, setDefaultDuration] = useState(String(b.defaultDuration));
  const [openTime, setOpenTime] = useState(formatTime12(b.openTime));
  const [closeTime, setCloseTime] = useState(formatTime12(b.closeTime));
  const [lunchBreakEnabled, setLunchBreakEnabled] = useState(b.lunchBreakEnabled);
  const [lunchStart, setLunchStart] = useState(formatTime12(b.lunchStartTime));
  const [lunchEnd, setLunchEnd] = useState(formatTime12(b.lunchEndTime));
  const [workingDays, setWorkingDays] = useState(b.workingDays);
  const [loyaltyEnabled, setLoyaltyEnabled] = useState(b.loyaltyEnabled);

  const [masterTarget, setMasterTarget] = useState<'creds' | 'demo' | 'reset' | null>(null);
  const [masterKey, setMasterKey] = useState('');
  const [masterError, setMasterError] = useState('');
  const [verifiedMaster, setVerifiedMaster] = useState('');
  const [confirmTarget, setConfirmTarget] = useState<'demo' | 'reset' | null>(null);
  const [showCreds, setShowCreds] = useState(false);
  const [newUser, setNewUser] = useState('');
  const [newPass, setNewPass] = useState('');
  const [newPassConfirm, setNewPassConfirm] = useState('');
  const [credsError, setCredsError] = useState('');

  const [backupBusy, setBackupBusy] = useState(false);
  const [pendingRestore, setPendingRestore] = useState<AppData | null>(null);
  const restoreInputRef = useRef<HTMLInputElement>(null);
  const logoInputRef = useRef<HTMLInputElement>(null);

  const currencyOptions = ['MXN', 'USD', 'EUR', 'COP', 'ARS', 'CLP', 'PEN'];

  function saveBusiness() {
    const parsedOpen = parseTimeInput(openTime) ?? b.openTime;
    const parsedClose = parseTimeInput(closeTime) ?? b.closeTime;
    const parsedLunchStart = parseTimeInput(lunchStart) ?? b.lunchStartTime;
    const parsedLunchEnd = parseTimeInput(lunchEnd) ?? b.lunchEndTime;
    updateBusiness({
      name: name.trim() || 'Barber Pro',
      address: address.trim(),
      phone: phone.trim(),
      whatsapp: whatsapp.trim(),
      email: email.trim(),
      currency: currency.trim() || 'MXN',
      taxRate: Math.max(0, Number(taxRate.replace(',', '.')) || 0),
      defaultDuration: Math.max(5, Math.round(Number(defaultDuration) || 30)),
      openTime: parsedOpen,
      closeTime: parsedClose,
      lunchBreakEnabled,
      lunchStartTime: parsedLunchStart,
      lunchEndTime: parsedLunchEnd,
      workingDays: workingDays.trim() || '1,2,3,4,5,6',
      loyaltyEnabled,
    });
    toast('Datos del negocio guardados');
  }

  async function pickLogo(file: File | null) {
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      toast('Elige una imagen', 'error');
      return;
    }
    try {
      const result = await readLogo(file);
      updateBusiness({ logo: result });
      toast('Logo actualizado');
    } catch {
      toast('No se pudo leer la imagen', 'error');
    }
  }

  async function continueMaster() {
    if (!(await verifyMaster(masterKey))) {
      setMasterError('Contraseña maestra incorrecta');
      return;
    }
    const target = masterTarget;
    const key = masterKey;
    setVerifiedMaster(key);
    setMasterKey('');
    setMasterError('');
    setMasterTarget(null);
    if (target === 'creds') {
      setNewUser(data.auth.username);
      setNewPass('');
      setNewPassConfirm('');
      setCredsError('');
      setShowCreds(true);
    } else if (target === 'demo') {
      setConfirmTarget('demo');
    } else if (target === 'reset') {
      setConfirmTarget('reset');
    }
  }

  async function confirmAction() {
    const action = confirmTarget;
    const key = verifiedMaster;
    setConfirmTarget(null);
    setVerifiedMaster('');
    if (action === 'demo') {
      const err = await addDemo(key);
      if (err) toast(err, 'error');
      else toast('Datos demo agregados');
    } else if (action === 'reset') {
      const err = await factoryReset(key);
      if (err) toast(err, 'error');
      else toast('App restablecida. Inicia sesión de nuevo.');
    }
  }

  async function saveCreds() {
    if (newUser.trim().length < 3) {
      setCredsError('El usuario debe tener al menos 3 caracteres');
      return;
    }
    if (newPass.length < 4) {
      setCredsError('La contraseña debe tener al menos 4 caracteres');
      return;
    }
    if (newPass !== newPassConfirm) {
      setCredsError('Las contraseñas no coinciden');
      return;
    }
    const err = await changeCredentials(verifiedMaster, newUser, newPass);
    if (err) {
      setCredsError(err);
      return;
    }
    setShowCreds(false);
    setVerifiedMaster('');
    setNewPass('');
    setNewPassConfirm('');
    setCredsError('');
    toast('Credenciales actualizadas');
  }

  async function doBackup() {
    if (backupBusy) return;
    setBackupBusy(true);
    try {
      const msg = await exportBackup(data);
      toast(msg);
    } catch (err) {
      toast(err instanceof Error ? err.message : 'No se pudo guardar el respaldo', 'error');
    } finally {
      setBackupBusy(false);
    }
  }

  async function onRestoreFile(file: File | null) {
    if (!file) return;
    try {
      const restored = await readBackupFile(file);
      setPendingRestore(restored);
    } catch (err) {
      toast(err instanceof Error ? err.message : 'Respaldo no válido', 'error');
    }
  }

  function confirmRestore() {
    const restored = pendingRestore;
    setPendingRestore(null);
    if (!restored) return;
    if (!replaceData(restored)) {
      toast('Respaldo no válido', 'error');
      return;
    }
    toast('Respaldo restaurado. Inicia sesión con tus credenciales.');
    logout();
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-base font-extrabold tracking-tight text-ink">Ajustes del negocio</h2>
        <p className="text-xs text-muted">Datos, seguridad, respaldo e impresora</p>
      </div>

      <Card className="space-y-4">
        <SectionTitle title="Logo del negocio" subtitle="Se muestra en tickets y encabezados." />
        <div className="flex items-center gap-4">
          {b.logo ? (
            <img src={b.logo} alt="Logo" className="h-16 w-16 shrink-0 rounded-full border border-outline bg-white object-cover" />
          ) : (
            <span className="flex h-16 w-16 shrink-0 items-center justify-center rounded-full bg-primarycontainer text-electric">
              <ImagePlus className="h-7 w-7" />
            </span>
          )}
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" icon={<ImagePlus className="h-4 w-4" />} onClick={() => logoInputRef.current?.click()}>
              Seleccionar
            </Button>
            {b.logo && (
              <Button variant="ghost" size="sm" icon={<Trash2 className="h-4 w-4" />} onClick={() => { updateBusiness({ logo: '' }); toast('Logo quitado'); }}>
                Quitar
              </Button>
            )}
          </div>
          <input
            ref={logoInputRef}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={(e) => { pickLogo(e.target.files?.[0] ?? null); e.target.value = ''; }}
          />
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Nombre comercial" required className="sm:col-span-2">
            <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Nombre de tu barbería" />
          </Field>
          <Field label="Dirección" className="sm:col-span-2">
            <Input value={address} onChange={(e) => setAddress(e.target.value)} placeholder="Calle, número, colonia" />
          </Field>
          <Field label="Teléfono">
            <Input value={phone} onChange={(e) => setPhone(e.target.value)} inputMode="tel" type="tel" />
          </Field>
          <Field label="WhatsApp">
            <Input value={whatsapp} onChange={(e) => setWhatsapp(e.target.value)} inputMode="tel" type="tel" />
          </Field>
          <Field label="Correo" className="sm:col-span-2">
            <Input value={email} onChange={(e) => setEmail(e.target.value)} inputMode="email" type="email" />
          </Field>
          <Field label="Moneda">
            <select
              value={currencyOptions.includes(currency) ? currency : 'MXN'}
              onChange={(e) => setCurrency(e.target.value)}
              className="w-full appearance-none rounded-xl border border-outline bg-white px-3.5 py-2.5 text-base text-ink outline-none focus:border-electric focus:ring-2 focus:ring-electric/20"
            >
              {currencyOptions.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Field>
          <Field label="IVA %">
            <Input value={taxRate} onChange={(e) => setTaxRate(e.target.value.replace(/[^0-9.]/g, ''))} inputMode="decimal" />
          </Field>
          <Field label="Duración predeterminada (min)" hint="Se usa cuando un servicio no define duración.">
            <Input value={defaultDuration} onChange={(e) => setDefaultDuration(e.target.value.replace(/[^0-9]/g, ''))} inputMode="numeric" />
          </Field>
          <Field label="Días laborables (1=Lun..7=Dom)">
            <Input value={workingDays} onChange={(e) => setWorkingDays(e.target.value)} inputMode="numeric" />
          </Field>
          <Field label="Hora de apertura">
            <Input value={openTime} onChange={(e) => setOpenTime(e.target.value)} placeholder="9:00 AM" />
          </Field>
          <Field label="Hora de cierre">
            <Input value={closeTime} onChange={(e) => setCloseTime(e.target.value)} placeholder="8:00 PM" />
          </Field>
        </div>

        <label className="flex items-center justify-between rounded-xl bg-lightbg px-3.5 py-3">
          <span>
            <span className="block text-sm font-semibold text-ink">Horario de comida</span>
            <span className="block text-xs text-muted">El negocio aparece cerrado en esas horas.</span>
          </span>
          <input type="checkbox" checked={lunchBreakEnabled} onChange={(e) => setLunchBreakEnabled(e.target.checked)} className="h-5 w-5 accent-electric" />
        </label>
        {lunchBreakEnabled && (
          <div className="grid grid-cols-2 gap-3">
            <Field label="Inicio de comida">
              <Input value={lunchStart} onChange={(e) => setLunchStart(e.target.value)} placeholder="2:00 PM" />
            </Field>
            <Field label="Fin de comida">
              <Input value={lunchEnd} onChange={(e) => setLunchEnd(e.target.value)} placeholder="3:00 PM" />
            </Field>
          </div>
        )}
        <label className="flex items-center justify-between rounded-xl bg-lightbg px-3.5 py-3">
          <span className="text-sm font-semibold text-ink">Fidelidad activa</span>
          <input type="checkbox" checked={loyaltyEnabled} onChange={(e) => setLoyaltyEnabled(e.target.checked)} className="h-5 w-5 accent-electric" />
        </label>

        <Button full icon={<Save className="h-4 w-4" />} onClick={saveBusiness}>Guardar cambios</Button>
      </Card>

      <Card className="space-y-3">
        <SectionTitle title="Módulos" />
        <div className="grid gap-2 sm:grid-cols-2">
          <Button variant="outline" icon={<Printer className="h-4 w-4" />} onClick={() => onOpen('impresoras')}>Impresoras</Button>
          <Button variant="outline" icon={<Bell className="h-4 w-4" />} onClick={() => onOpen('notificaciones')}>Notificaciones</Button>
        </div>
      </Card>

      <Card className="space-y-3">
        <SectionTitle title="Respaldo y restaurar" subtitle="Incluye todos los datos del negocio y las credenciales de acceso." />
        <Button full variant="outline" loading={backupBusy} icon={<Download className="h-4 w-4" />} onClick={doBackup}>
          Guardar respaldo en…
        </Button>
        <Button full variant="outline" icon={<FileUp className="h-4 w-4" />} onClick={() => restoreInputRef.current?.click()}>
          Restaurar respaldo desde archivo…
        </Button>
        <input
          ref={restoreInputRef}
          type="file"
          accept="*/*"
          className="hidden"
          onChange={(e) => { void onRestoreFile(e.target.files?.[0] ?? null); e.target.value = ''; }}
        />
        <p className="text-xs text-muted">Se reemplazan todos los datos, ajustes, el usuario y la contraseña por los del respaldo elegido.</p>
      </Card>

      <Card className="space-y-3">
        <SectionTitle title="Seguridad" subtitle="Solo el desarrollador puede cambiar las credenciales (requiere contraseña maestra)." />
        <Button full variant="outline" icon={<Lock className="h-4 w-4" />} onClick={() => { setMasterKey(''); setMasterError(''); setMasterTarget('creds'); }}>
          Cambiar usuario y contraseña
        </Button>
        <Button full variant="outline" icon={<PlusCircle className="h-4 w-4" />} onClick={() => { setMasterKey(''); setMasterError(''); setMasterTarget('demo'); }}>
          Agregar datos demo para pruebas
        </Button>
        <Button full variant="outline" icon={<RefreshCcw className="h-4 w-4" />} onClick={() => { setMasterKey(''); setMasterError(''); setMasterTarget('reset'); }}>
          Restablecer credenciales de fábrica
        </Button>
        <p className="text-xs text-muted">
          El restablecimiento borra toda la configuración y los datos del negocio (incluida la cuenta) y cierra la sesión. Podrás recuperar todo con tu respaldo anterior.
        </p>
      </Card>

      <Button full variant="ghost" className="text-danger hover:bg-[#fbe3e5]" icon={<LogOut className="h-4 w-4" />} onClick={logout}>
        Cerrar sesión
      </Button>

      {/* Contraseña maestra */}
      <Modal
        open={masterTarget !== null}
        title="Contraseña maestra"
        onClose={() => { setMasterTarget(null); setMasterKey(''); setMasterError(''); }}
        footer={
          <>
            <Button variant="ghost" onClick={() => { setMasterTarget(null); setMasterKey(''); setMasterError(''); }}>Cancelar</Button>
            <Button icon={<KeyRound className="h-4 w-4" />} onClick={continueMaster}>Continuar</Button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-muted">
            {masterTarget === 'creds' && 'Ingresa la contraseña maestra para cambiar las credenciales.'}
            {masterTarget === 'demo' && 'Ingresa la contraseña maestra para agregar los datos demo.'}
            {masterTarget === 'reset' && 'Ingresa la contraseña maestra para restablecer la app de fábrica.'}
          </p>
          <Field label="Contraseña maestra" error={masterError || undefined}>
            <Input
              type="password"
              inputMode="numeric"
              autoComplete="off"
              value={masterKey}
              onChange={(e) => { setMasterKey(e.target.value); setMasterError(''); }}
              placeholder="••••"
              onKeyDown={(e) => { if (e.key === 'Enter') void continueMaster(); }}
            />
          </Field>
        </div>
      </Modal>

      {/* Confirmación demo / reset */}
      <Modal
        open={confirmTarget !== null}
        title={confirmTarget === 'reset' ? 'Restablecer credenciales de fábrica' : 'Agregar datos demo'}
        onClose={() => { setConfirmTarget(null); setVerifiedMaster(''); }}
        footer={
          <>
            <Button variant="ghost" onClick={() => { setConfirmTarget(null); setVerifiedMaster(''); }}>Cancelar</Button>
            <Button variant={confirmTarget === 'reset' ? 'danger' : 'primary'} icon={confirmTarget === 'reset' ? <ShieldAlert className="h-4 w-4" /> : <PlusCircle className="h-4 w-4" />} onClick={confirmAction}>
              {confirmTarget === 'reset' ? 'Restablecer' : 'Agregar'}
            </Button>
          </>
        }
      >
        <p className="text-sm text-muted">
          {confirmTarget === 'reset'
            ? 'Se borrarán todos los datos y la configuración del negocio, se restablecerá la cuenta a los valores de fábrica y se cerrará la sesión. Podrás recuperar todo con tu respaldo anterior. ¿Deseas continuar?'
            : 'Se agregarán datos de ejemplo (clientes, citas, ventas y caja) para probar todas las funciones. No se borran tus datos actuales. ¿Deseas continuar?'}
        </p>
      </Modal>

      {/* Nuevas credenciales */}
      <Modal
        open={showCreds}
        title="Nuevas credenciales"
        onClose={() => { setShowCreds(false); setVerifiedMaster(''); }}
        footer={
          <>
            <Button variant="ghost" onClick={() => { setShowCreds(false); setVerifiedMaster(''); }}>Cancelar</Button>
            <Button onClick={saveCreds}>Guardar</Button>
          </>
        }
      >
        <div className="space-y-3">
          <Field label="Nuevo usuario">
            <Input value={newUser} onChange={(e) => { setNewUser(e.target.value); setCredsError(''); }} autoCapitalize="off" autoCorrect="off" />
          </Field>
          <Field label="Nueva contraseña">
            <Input type="password" value={newPass} onChange={(e) => { setNewPass(e.target.value); setCredsError(''); }} />
          </Field>
          <Field label="Confirmar contraseña">
            <Input type="password" value={newPassConfirm} onChange={(e) => { setNewPassConfirm(e.target.value); setCredsError(''); }} />
          </Field>
          {credsError && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{credsError}</p>}
        </div>
      </Modal>

      {/* Confirmación de restauración */}
      <Modal
        open={!!pendingRestore}
        title="Restaurar respaldo"
        onClose={() => setPendingRestore(null)}
        footer={
          <>
            <Button variant="ghost" onClick={() => setPendingRestore(null)}>Cancelar</Button>
            <Button onClick={confirmRestore}>Restaurar</Button>
          </>
        }
      >
        <p className="text-sm text-muted">
          Se reemplazarán todos los datos, ajustes, el usuario y la contraseña actuales por los del archivo elegido. Después deberás iniciar sesión con las credenciales del respaldo. ¿Deseas continuar?
        </p>
      </Modal>
    </div>
  );
}
