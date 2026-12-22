// Compila la APK de Android usando un JDK 21 detectado automáticamente.
// Uso: npm run apk (o node scripts/build-apk.mjs)
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const androidDir = path.join(root, 'android');
const isWindows = process.platform === 'win32';
const javaName = isWindows ? 'java.exe' : 'java';

function javaMajor(javaBin) {
  try {
    const res = spawnSync(javaBin, ['-version'], { encoding: 'utf8' });
    const text = `${res.stdout ?? ''}\n${res.stderr ?? ''}`;
    const match = /version "(\d+)/.exec(text);
    return match ? Number(match[1]) : null;
  } catch {
    return null;
  }
}

function candidates() {
  const home = os.homedir();
  const list = [];
  if (process.env.JAVA21_HOME) list.push(process.env.JAVA21_HOME);
  if (process.env.JAVA_HOME) list.push(process.env.JAVA_HOME);

  const roots = [
    path.join(home, '.jdks'),
    path.join(home, '.gradle', 'jdks'),
    '/usr/lib/jvm',
    '/Library/Java/JavaVirtualMachines',
    'C:\\Program Files\\Java',
    'C:\\Program Files\\Eclipse Adoptium',
    'C:\\Program Files\\Microsoft',
    'C:\\Program Files\\Zulu',
    'C:\\Program Files\\BellSoft',
    'C:\\Program Files\\Android\\Android Studio\\jbr',
    '/Applications/Android Studio.app/Contents/jbr/Contents/Home',
  ];

  for (const dir of roots) {
    if (!fs.existsSync(dir)) continue;
    let stat;
    try {
      stat = fs.statSync(dir);
    } catch {
      continue;
    }
    if (stat.isFile()) continue;
    list.push(dir);
    try {
      for (const entry of fs.readdirSync(dir)) {
        const child = path.join(dir, entry);
        try {
          if (fs.statSync(child).isDirectory()) list.push(child);
        } catch {
          // Entrada ilegible: se ignora.
        }
      }
    } catch {
      // Directorio ilegible: se ignora.
    }
  }
  return list;
}

function findJdk21() {
  const seen = new Set();
  for (const dir of candidates()) {
    const key = dir.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    const javaBin = path.join(dir, 'bin', javaName);
    if (!fs.existsSync(javaBin)) continue;
    if (javaMajor(javaBin) === 21) return dir;
  }
  return null;
}

const jdk21 = findJdk21();
if (!jdk21) {
  console.error('No se encontró un JDK 21. Instala JDK 21 o define JAVA21_HOME con la carpeta del JDK.');
  process.exit(1);
}

console.log(`Usando JDK 21: ${jdk21}`);

const env = { ...process.env, JAVA_HOME: jdk21 };
env.PATH = `${path.join(jdk21, 'bin')}${path.delimiter}${env.PATH ?? ''}`;

const gradlew = isWindows ? path.join(androidDir, 'gradlew.bat') : './gradlew';
const res = spawnSync(gradlew, ['assembleDebug'], {
  cwd: androidDir,
  env,
  stdio: 'inherit',
  shell: isWindows,
});

if (res.error) {
  console.error(`No se pudo ejecutar Gradle: ${res.error.message}`);
  process.exit(1);
}
if (res.status !== 0) process.exit(res.status ?? 1);

const apkDir = path.join(androidDir, 'app', 'build', 'outputs', 'apk', 'debug');
const apks = fs.existsSync(apkDir) ? fs.readdirSync(apkDir).filter((f) => f.endsWith('.apk')) : [];
console.log(apks.length ? `APK listo: ${path.join(apkDir, apks[0])}` : `APK listo en ${apkDir}`);
