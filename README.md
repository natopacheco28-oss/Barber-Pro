# BARBER PRO

Aplicación Android nativa para administración de barberías.

## Requisitos

- Android 9.0 (API 28) o superior.
- Permisos: Bluetooth, notificaciones, cámara (opcional).

## Instalación

1. Descargue el APK desde los artefactos de GitHub Actions o desde `app/build/outputs/apk/debug/`.
2. Instale en el dispositivo Android (permita instalación de fuentes desconocidas).
3. Abra la app y complete la configuración inicial.

## Compilación

```bash
./gradlew assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/`.

## Módulos

- Panel principal
- Agenda (diaria/semanal/mensual)
- Clientes
- Servicios
- Barberos
- Fidelidad y recompensas
- Caja
- Reportes
- Notificaciones y WhatsApp manual
- Impresoras térmicas Bluetooth
- Ajustes y respaldo

## WhatsApp

Los mensajes se preparan y abren WhatsApp oficial. El usuario debe presionar ENVIAR manualmente. No se utiliza WhatsApp Business API.

## Impresoras

Soporta impresoras térmicas Bluetooth compatibles ESC/POS de 58 mm y 80 mm.

## Licencia

Uso comercial.