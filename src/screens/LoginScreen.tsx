import { useRef, useState, type FormEvent } from 'react';
import { Eye, EyeOff, FileUp, KeyRound, Lock, LogIn, RotateCcw, User } from 'lucide-react';
import { useApp } from '../store/AppContext';
import { loadRemembered } from '../lib/storage';
import { readBackupFile } from '../lib/backup';
import type { AppData } from '../lib/types';
import { Button, Field, Input, Modal } from '../components/ui';

export function LoginScreen() {
  const { data, login, replaceData, verifyMaster, toast } = useApp();
  const remembered = loadRemembered();
  const [username, setUsername] = useState(remembered?.username ?? '');
  const [password, setPassword] = useState(remembered?.password ?? '');
  const [remember, setRemember] = useState(!!remembered);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loggingIn, setLoggingIn] = useState(false);

  const [masterOpen, setMasterOpen] = useState(false);
  const [masterKey, setMasterKey] = useState('');
  const [masterError, setMasterError] = useState('');
  const [pendingRestore, setPendingRestore] = useState<AppData | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError('');
    setLoggingIn(true);
    try {
      const err = await login(username, password, remember);
      if (err) setError(err);
    } catch {
      setError('No se pudo iniciar sesión');
    } finally {
      setLoggingIn(false);
    }
  }

  async function continueMaster() {
    if (!(await verifyMaster(masterKey))) {
      setMasterError('Contraseña maestra incorrecta');
      return;
    }
    setMasterOpen(false);
    setMasterKey('');
    setMasterError('');
    fileRef.current?.click();
  }

  async function onFile(file: File | null) {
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
    setUsername(restored.auth.username);
    setPassword('');
    setRemember(false);
    setError('');
    toast('Usuario y contraseña restaurados. Escribe tu contraseña para entrar.');
  }

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center overflow-hidden bg-lightbg px-5 py-10">
      <div className="pointer-events-none absolute -left-24 -top-24 h-72 w-72 rounded-full bg-electric/15 blur-3xl" />
      <div className="pointer-events-none absolute -bottom-24 -right-20 h-72 w-72 rounded-full bg-turquoise/20 blur-3xl" />

      <div className="relative z-10 w-full max-w-sm">
        <div className="mb-6 flex flex-col items-center text-center">
          {data.business.logo ? (
            <img src={data.business.logo} alt="Logo" className="h-16 w-16 rounded-3xl border border-outline/70 bg-white object-contain p-1.5 shadow-card" />
          ) : (
            <div className="flex h-16 w-16 items-center justify-center rounded-3xl bg-gradient-to-br from-electric to-turquoise text-3xl font-black text-white shadow-fab">
              B
            </div>
          )}
          <h1 className="mt-3 text-2xl font-extrabold tracking-tight text-ink">
            {data.business.name.trim() || 'Barber Pro'}
          </h1>
          <p className="mt-1 text-sm text-muted">Citas, cobros e impresión térmica</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4 rounded-3xl border border-outline/60 bg-white p-6 shadow-xl">
          <Field label="Usuario">
            <div className="relative">
              <User className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
              <Input
                value={username}
                onChange={(e) => { setUsername(e.target.value); setError(''); }}
                placeholder="Escribe tu usuario"
                autoCapitalize="off"
                autoCorrect="off"
                spellCheck={false}
                autoComplete="username"
                className="pl-10"
              />
            </div>
          </Field>

          <Field label="Contraseña">
            <div className="relative">
              <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
              <Input
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => { setPassword(e.target.value); setError(''); }}
                placeholder="Escribe tu contraseña"
                autoComplete="current-password"
                className="pl-10 pr-12"
              />
              <button
                type="button"
                onClick={() => setShowPassword((v) => !v)}
                className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-muted transition-transform duration-150 ease-out active:scale-95"
                aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </Field>

          <label className="flex cursor-pointer items-center gap-2.5 py-0.5 text-sm text-ink">
            <input
              type="checkbox"
              checked={remember}
              onChange={(e) => setRemember(e.target.checked)}
              className="h-5 w-5 rounded accent-electric"
            />
            Recordar usuario y contraseña
          </label>

          {error && <p className="rounded-xl bg-[#fbe3e5] px-3 py-2 text-sm font-medium text-[#b03a42]">{error}</p>}

          <Button type="submit" full size="lg" loading={loggingIn} icon={<LogIn className="h-5 w-5" />}>
            Entrar
          </Button>

          <button
            type="button"
            onClick={() => { setMasterKey(''); setMasterError(''); setMasterOpen(true); }}
            className="flex w-full items-center justify-center gap-2 rounded-2xl border border-outline bg-white px-4 py-3 text-sm font-semibold text-ink transition-[transform,background-color] duration-150 ease-out hover:bg-lightbg active:scale-[0.97]"
          >
            <RotateCcw className="h-4 w-4 text-electric" /> Restaurar usuario
          </button>
          <p className="text-center text-xs leading-relaxed text-muted">
            Restaura el usuario, la contraseña y todos los datos del negocio desde una copia de seguridad. Requiere contraseña maestra.
          </p>
        </form>
      </div>

      <input
        ref={fileRef}
        type="file"
        accept="*/*"
        className="hidden"
        onChange={(e) => { void onFile(e.target.files?.[0] ?? null); e.target.value = ''; }}
      />

      <Modal
        open={masterOpen}
        title="Contraseña maestra"
        onClose={() => { setMasterOpen(false); setMasterKey(''); setMasterError(''); }}
        footer={
          <>
            <Button variant="ghost" onClick={() => { setMasterOpen(false); setMasterKey(''); setMasterError(''); }}>Cancelar</Button>
            <Button icon={<KeyRound className="h-4 w-4" />} onClick={continueMaster}>Continuar</Button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-muted">Ingresa la contraseña maestra para restaurar el usuario y los datos.</p>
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

      <Modal
        open={!!pendingRestore}
        title="Restaurar usuario y datos"
        onClose={() => setPendingRestore(null)}
        footer={
          <>
            <Button variant="ghost" onClick={() => setPendingRestore(null)}>Cancelar</Button>
            <Button icon={<FileUp className="h-4 w-4" />} onClick={confirmRestore}>Restaurar</Button>
          </>
        }
      >
        <p className="text-sm text-muted">
          Se reemplazarán el usuario, la contraseña y todos los datos actuales por los del archivo elegido. Después escribe la contraseña del respaldo para entrar. ¿Deseas continuar?
        </p>
      </Modal>
    </div>
  );
}
