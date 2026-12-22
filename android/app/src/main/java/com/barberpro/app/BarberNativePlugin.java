package com.barberpro.app;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.app.Activity;
import android.content.Context;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.File;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.io.FileOutputStream;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;

import androidx.activity.result.ActivityResult;
import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Funciones nativas de Barber Pro (Capacitor):
 * - Detecta y abre WhatsApp / WhatsApp Business; abre enlaces externos.
 * - Busca, vincula, conecta e imprime en impresoras térmicas Bluetooth ESC/POS.
 * - Imprime tickets como texto o como imagen raster (GS v 0).
 */
@CapacitorPlugin(
    name = "BarberNative",
    permissions = {
        @Permission(
            alias = "bluetooth",
            strings = {
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            }
        ),
        @Permission(
            alias = "notifications",
            strings = {
                Manifest.permission.POST_NOTIFICATIONS
            }
        )
    }
)
public class BarberNativePlugin extends Plugin {
    private static final String PKG_WHATSAPP = "com.whatsapp";
    private static final String PKG_BUSINESS = "com.whatsapp.w4b";
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private BluetoothSocket printerSocket;
    private String printerAddress;

    private interface BluetoothAction {
        void run(PluginCall call);
    }

    private BluetoothAction pendingBluetoothAction;

    private boolean isInstalled(String pkg) {
        try {
            getContext().getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void launch(Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(intent);
    }

    private void resolveOnUi(PluginCall call, JSObject result) {
        getActivity().runOnUiThread(() -> {
            try {
                call.resolve(result);
            } catch (Exception ignored) {
                // La llamada ya no está activa.
            }
        });
    }

    private void rejectOnUi(PluginCall call, String message) {
        getActivity().runOnUiThread(() -> {
            try {
                call.reject(message);
            } catch (Exception ignored) {
                // La llamada ya no está activa.
            }
        });
    }

    private void runWithBluetooth(PluginCall call, BluetoothAction action) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            action.run(call);
            return;
        }
        if (getPermissionState("bluetooth") == PermissionState.GRANTED) {
            action.run(call);
            return;
        }
        pendingBluetoothAction = action;
        getActivity().runOnUiThread(() -> requestPermissionForAlias("bluetooth", call, "bluetoothPermissionCallback"));
    }

    @PermissionCallback
    private void bluetoothPermissionCallback(PluginCall call) {
        BluetoothAction action = pendingBluetoothAction;
        pendingBluetoothAction = null;
        if (getPermissionState("bluetooth") == PermissionState.GRANTED && action != null) {
            action.run(call);
        } else {
            call.reject("Permiso de Bluetooth denegado");
        }
    }

    @PluginMethod
    public void whatsappStatus(PluginCall call) {
        JSObject result = new JSObject();
        result.put("whatsapp", isInstalled(PKG_WHATSAPP));
        result.put("business", isInstalled(PKG_BUSINESS));
        call.resolve(result);
    }

    @PluginMethod
    public void openWhatsApp(PluginCall call) {
        String phone = call.getString("phone", "");
        String text = call.getString("text", "");
        boolean preferBusiness = Boolean.TRUE.equals(call.getBoolean("preferBusiness", false));

        JSObject result = new JSObject();
        if (phone == null || phone.isEmpty()) {
            result.put("opened", false);
            result.put("method", "none");
            call.resolve(result);
            return;
        }

        boolean hasWhatsapp = isInstalled(PKG_WHATSAPP);
        boolean hasBusiness = isInstalled(PKG_BUSINESS);

        String targetPackage = null;
        String method = "none";
        if (preferBusiness && hasBusiness) {
            targetPackage = PKG_BUSINESS;
            method = "business";
        } else if (hasWhatsapp) {
            targetPackage = PKG_WHATSAPP;
            method = "app";
        } else if (hasBusiness) {
            targetPackage = PKG_BUSINESS;
            method = "business";
        }

        if (targetPackage != null) {
            try {
                String schemeUrl = "whatsapp://send?phone=" + Uri.encode(phone) + "&text=" + Uri.encode(text);
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(schemeUrl));
                intent.setPackage(targetPackage);
                launch(intent);
                result.put("opened", true);
                result.put("method", method);
                call.resolve(result);
                return;
            } catch (Exception ignored) {
                // Continúa con el enlace universal dentro de la misma app.
            }
            try {
                String waMe = "https://wa.me/" + Uri.encode(phone) + "?text=" + Uri.encode(text);
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(waMe));
                intent.setPackage(targetPackage);
                launch(intent);
                result.put("opened", true);
                result.put("method", method);
                call.resolve(result);
                return;
            } catch (Exception ignored) {
                // Continúa con WhatsApp Web.
            }
        }

        try {
            String webUrl = "https://web.whatsapp.com/send?phone=" + Uri.encode(phone) + "&text=" + Uri.encode(text);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl));
            launch(intent);
            result.put("opened", true);
            result.put("method", "web");
            call.resolve(result);
        } catch (Exception e) {
            result.put("opened", false);
            result.put("method", "none");
            call.resolve(result);
        }
    }

    @PluginMethod
    public void openExternal(PluginCall call) {
        String url = call.getString("url", "");
        if (url == null || url.isEmpty()) {
            call.reject("URL vacía");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            launch(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("No se pudo abrir el enlace", e);
        }
    }

    // ---------------------------------------------------------------------
    // Notificaciones locales de citas
    // ---------------------------------------------------------------------

    private boolean notificationsGranted() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return ContextCompat.checkSelfPermission(getContext(), Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED;
    }

    @PluginMethod
    public void getNotificationPermission(PluginCall call) {
        JSObject result = new JSObject();
        result.put("granted", notificationsGranted());
        call.resolve(result);
    }

    @PluginMethod
    public void requestNotificationPermission(PluginCall call) {
        if (notificationsGranted()) {
            JSObject result = new JSObject();
            result.put("granted", true);
            call.resolve(result);
            return;
        }
        if (getActivity() == null) {
            JSObject result = new JSObject();
            result.put("granted", false);
            call.resolve(result);
            return;
        }
        // El diálogo del sistema se pide desde el hilo principal.
        getActivity().runOnUiThread(() -> requestPermissionForAlias("notifications", call, "notificationPermissionCallback"));
    }

    @PermissionCallback
    private void notificationPermissionCallback(PluginCall call) {
        if (call == null) return;
        JSObject result = new JSObject();
        result.put("granted", notificationsGranted());
        call.resolve(result);
    }

    /** Recibe la lista de avisos futuros y reemplaza las alarmas anteriores. */
    @PluginMethod
    public void syncAppointmentReminders(PluginCall call) {
        JSONArray incoming = call.getArray("reminders");
        List<ReminderScheduler.Reminder> list = new ArrayList<>();
        if (incoming != null) {
            for (int i = 0; i < incoming.length(); i++) {
                JSONObject o = incoming.optJSONObject(i);
                if (o == null) continue;
                ReminderScheduler.Reminder r = new ReminderScheduler.Reminder();
                r.key = o.optString("key", "");
                r.appointmentId = o.optString("appointmentId", "");
                r.title = o.optString("title", "Recordatorio de cita");
                r.body = o.optString("body", "");
                r.date = o.optString("date", "");
                r.startTime = o.optString("startTime", "");
                r.minutesBefore = o.has("minutesBefore") ? o.optInt("minutesBefore", -1) : -1;
                r.triggerAt = o.optLong("triggerAt", 0);
                list.add(r);
            }
        }
        ReminderScheduler.sync(getContext(), list);
        JSObject result = new JSObject();
        result.put("scheduled", list.size());
        call.resolve(result);
    }

    /** Devuelve los avisos que sonaron mientras la app estaba cerrada y los limpia. */
    @PluginMethod
    public void getPendingBellNotifications(PluginCall call) {
        JSONArray pending = ReminderScheduler.takePendingBell(getContext());
        JSObject result = new JSObject();
        result.put("notifications", pending);
        call.resolve(result);
    }

    // ---------------------------------------------------------------------
    // Impresoras térmicas Bluetooth
    // ---------------------------------------------------------------------

    private BluetoothAdapter getAdapter() {
        return BluetoothAdapter.getDefaultAdapter();
    }

    private synchronized void closePrinterSocket() {
        if (printerSocket != null) {
            try {
                printerSocket.close();
            } catch (Exception ignored) {
                // Nada que cerrar.
            }
            printerSocket = null;
        }
        printerAddress = null;
    }

    private void addDevice(JSONArray devices, Set<String> seen, BluetoothDevice device) {
        if (device == null) return;
        String address;
        try {
            address = device.getAddress();
        } catch (Exception e) {
            return;
        }
        if (address == null || seen.contains(address)) return;
        seen.add(address);
        String name;
        try {
            name = device.getName();
        } catch (Exception e) {
            name = null;
        }
        if (TextUtils.isEmpty(name)) name = "Impresora";
        boolean bonded = false;
        try {
            bonded = device.getBondState() == BluetoothDevice.BOND_BONDED;
        } catch (Exception ignored) {
            // Sin estado de vinculación.
        }
        JSObject item = new JSObject();
        item.put("name", name);
        item.put("address", address);
        item.put("bonded", bonded);
        devices.put(item);
    }

    @PluginMethod
    public void scanPrinters(PluginCall call) {
        runWithBluetooth(call, c -> {
            BluetoothAdapter adapter = getAdapter();
            if (adapter == null) {
                rejectOnUi(c, "Este teléfono no tiene Bluetooth");
                return;
            }
            try {
                if (!adapter.isEnabled()) {
                    rejectOnUi(c, "Activa el Bluetooth del teléfono e intenta de nuevo");
                    return;
                }
            } catch (Exception e) {
                rejectOnUi(c, "Activa el Bluetooth del teléfono e intenta de nuevo");
                return;
            }

            final JSONArray devices = new JSONArray();
            final Set<String> seen = new HashSet<>();
            try {
                for (BluetoothDevice d : adapter.getBondedDevices()) {
                    addDevice(devices, seen, d);
                }
            } catch (Exception ignored) {
                // Sin dispositivos vinculados disponibles.
            }

            final BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (BluetoothDevice.ACTION_FOUND.equals(intent.getAction())) {
                        BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                        addDevice(devices, seen, device);
                    }
                }
            };

            IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
            try {
                // ACTION_FOUND lo envía el proceso Bluetooth del sistema: necesita RECEIVER_EXPORTED.
                ContextCompat.registerReceiver(getContext(), receiver, filter, ContextCompat.RECEIVER_EXPORTED);
            } catch (Exception e) {
                JSObject result = new JSObject();
                result.put("devices", devices);
                resolveOnUi(c, result);
                return;
            }

            boolean started;
            try {
                started = adapter.startDiscovery();
            } catch (Exception ignored) {
                started = false;
            }

            if (!started) {
                try {
                    getContext().unregisterReceiver(receiver);
                } catch (Exception ignored) {
                    // Ya se quitó el receptor.
                }
                JSObject result = new JSObject();
                result.put("devices", devices);
                resolveOnUi(c, result);
                return;
            }

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    getContext().unregisterReceiver(receiver);
                } catch (Exception ignored) {
                    // Ya se quitó el receptor.
                }
                try {
                    if (adapter.isDiscovering()) adapter.cancelDiscovery();
                } catch (Exception ignored) {
                    // Descubrimiento ya detenido.
                }
                JSObject result = new JSObject();
                result.put("devices", devices);
                resolveOnUi(c, result);
            }, 5500);
        });
    }

    @PluginMethod
    public void pairPrinter(PluginCall call) {
        String address = call.getString("address", "");
        runWithBluetooth(call, c -> {
            BluetoothAdapter adapter = getAdapter();
            if (adapter == null) {
                rejectOnUi(c, "Este teléfono no tiene Bluetooth");
                return;
            }
            try {
                BluetoothDevice device = adapter.getRemoteDevice(address);
                boolean started = device.createBond();
                JSObject result = new JSObject();
                result.put("started", started);
                resolveOnUi(c, result);
            } catch (Exception e) {
                rejectOnUi(c, "No se pudo iniciar la vinculación");
            }
        });
    }

    @PluginMethod
    public void connectPrinter(PluginCall call) {
        String address = call.getString("address", "");
        runWithBluetooth(call, c -> {
            BluetoothAdapter adapter = getAdapter();
            if (adapter == null) {
                rejectOnUi(c, "Este teléfono no tiene Bluetooth");
                return;
            }
            try {
                if (!adapter.isEnabled()) {
                    rejectOnUi(c, "Activa el Bluetooth del teléfono");
                    return;
                }
            } catch (Exception e) {
                rejectOnUi(c, "Activa el Bluetooth del teléfono");
                return;
            }

            new Thread(() -> {
                try {
                    synchronized (BarberNativePlugin.this) {
                        if (printerSocket != null && address.equals(printerAddress)) {
                            try {
                                printerSocket.getOutputStream();
                                JSObject result = new JSObject();
                                result.put("connected", true);
                                resolveOnUi(c, result);
                                return;
                            } catch (Exception ignored) {
                                closePrinterSocket();
                            }
                        } else {
                            closePrinterSocket();
                        }
                    }
                    try {
                        if (adapter.isDiscovering()) adapter.cancelDiscovery();
                    } catch (Exception ignored) {
                        // Sin descubrimiento activo.
                    }

                    BluetoothDevice device = adapter.getRemoteDevice(address);
                    BluetoothSocket socket = null;
                    try {
                        socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
                        socket.connect();
                    } catch (Exception firstError) {
                        try {
                            if (socket != null) socket.close();
                        } catch (Exception ignored) {
                            // Nada que cerrar.
                        }
                        socket = null;
                        try {
                            Method method = device.getClass().getMethod("createRfcommSocket", int.class);
                            socket = (BluetoothSocket) method.invoke(device, 1);
                            socket.connect();
                        } catch (Exception secondError) {
                            try {
                                if (socket != null) socket.close();
                            } catch (Exception ignored) {
                                // Nada que cerrar.
                            }
                            socket = null;
                        }
                    }

                    if (socket == null) {
                        rejectOnUi(c, "No se pudo conectar. Revisa que la impresora esté encendida y vinculada.");
                        return;
                    }

                    synchronized (BarberNativePlugin.this) {
                        printerSocket = socket;
                        printerAddress = address;
                    }
                    JSObject result = new JSObject();
                    result.put("connected", true);
                    resolveOnUi(c, result);
                } catch (Exception e) {
                    rejectOnUi(c, "No se pudo conectar con la impresora");
                }
            }).start();
        });
    }

    @PluginMethod
    public void disconnectPrinter(PluginCall call) {
        closePrinterSocket();
        call.resolve();
    }

    private String sanitizeForPrinter(String input) {
        if (input == null) return "";
        // CP850 incluye los acentos del español; solo se cambian símbolos que no existen.
        return input
            .replace('\u2014', '-')
            .replace('\u2013', '-')
            .replace('\u2026', '.')
            .replace('\u2022', '*')
            .replace('\u00B7', '-');
    }

    @PluginMethod
    public void printText(PluginCall call) {
        String text = call.getString("text", "");
        runWithBluetooth(call, c -> {
            new Thread(() -> {
                try {
                    BluetoothSocket socket;
                    synchronized (BarberNativePlugin.this) {
                        socket = printerSocket;
                    }
                    if (socket == null) {
                        rejectOnUi(c, "La impresora no está conectada");
                        return;
                    }
                    OutputStream out = socket.getOutputStream();
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    buffer.write(new byte[]{0x1B, 0x40});
                    // Código de página CP850 (español) y texto en la misma codificación.
                    buffer.write(new byte[]{0x1B, 0x74, 0x02});
                    String clean = sanitizeForPrinter(text);
                    Charset printerCharset;
                    try {
                        printerCharset = Charset.forName("IBM850");
                    } catch (Exception ignored) {
                        printerCharset = StandardCharsets.ISO_8859_1;
                    }
                    buffer.write(clean.getBytes(printerCharset));
                    buffer.write(new byte[]{0x0A, 0x0A, 0x0A, 0x0A});
                    buffer.write(new byte[]{0x1D, 0x56, 0x42, 0x00});
                    byte[] payload = buffer.toByteArray();
                    int offset = 0;
                    while (offset < payload.length) {
                        int len = Math.min(2048, payload.length - offset);
                        out.write(payload, offset, len);
                        offset += len;
                    }
                    out.flush();
                    JSObject result = new JSObject();
                    result.put("printed", true);
                    resolveOnUi(c, result);
                } catch (Exception e) {
                    closePrinterSocket();
                    rejectOnUi(c, "No se pudo imprimir. Revisa la impresora y vuelve a conectarla.");
                }
            }).start();
        });
    }

    /**
     * Imprime el ticket completo como imagen monocroma con el comando raster
     * ESC/POS GS v 0. Evita que algunas impresoras impriman símbolos después
     * del logotipo.
     */
    @PluginMethod
    public void printBitmap(PluginCall call) {
        String base64 = call.getString("imageBase64", "");
        if (base64 == null || base64.isEmpty()) {
            rejectOnUi(call, "Imagen del ticket vacía");
            return;
        }
        runWithBluetooth(call, c -> {
            new Thread(() -> {
                try {
                    byte[] imageBytes = Base64.decode(base64, Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                    if (bmp == null) {
                        rejectOnUi(c, "No se pudo leer la imagen del ticket");
                        return;
                    }
                    // Ancho estándar del cabezal: 384 puntos (58 mm) o 576 puntos (80 mm).
                    Integer widthMm = call.getInt("widthMm", 58);
                    int dots = widthMm != null && widthMm >= 80 ? 576 : 384;
                    if (bmp.getWidth() != dots) {
                        int newHeight = Math.max(1, Math.round(bmp.getHeight() * (dots / (float) bmp.getWidth())));
                        bmp = Bitmap.createScaledBitmap(bmp, dots, newHeight, true);
                    }
                    int width = bmp.getWidth();
                    int height = bmp.getHeight();
                    if (width <= 0 || height <= 0) {
                        rejectOnUi(c, "Imagen del ticket inválida");
                        return;
                    }
                    int widthBytes = (width + 7) / 8;
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    buffer.write(new byte[]{0x1B, 0x40}); // Inicializar
                    buffer.write(new byte[]{0x1B, 0x33, 0x00}); // Sin espacio extra entre líneas
                    // Se envía por franjas: las impresoras económicas tienen poca memoria.
                    int bandRows = 128;
                    int[] row = new int[width];
                    byte[] raster = new byte[widthBytes];
                    for (int startY = 0; startY < height; startY += bandRows) {
                        int rows = Math.min(bandRows, height - startY);
                        buffer.write(new byte[]{
                            0x1D, 0x76, 0x30, 0x00, // GS v 0 raster
                            (byte) (widthBytes & 255),
                            (byte) ((widthBytes >> 8) & 255),
                            (byte) (rows & 255),
                            (byte) ((rows >> 8) & 255)
                        });
                        for (int y = startY; y < startY + rows; y++) {
                            bmp.getPixels(row, 0, width, 0, y, width, 1);
                            Arrays.fill(raster, (byte) 0);
                            for (int x = 0; x < width; x++) {
                                int p = row[x];
                                int a = (p >>> 24) & 255;
                                if (a < 96) continue;
                                int r = (p >> 16) & 255;
                                int g = (p >> 8) & 255;
                                int b = p & 255;
                                int gray = (r * 299 + g * 587 + b * 114) / 1000;
                                if (gray < 170) {
                                    raster[x / 8] |= (byte) (0x80 >> (x % 8));
                                }
                            }
                            buffer.write(raster);
                        }
                    }
                    buffer.write(new byte[]{0x0A, 0x0A, 0x0A});
                    buffer.write(new byte[]{0x1D, 0x56, 0x42, 0x00}); // Corte de papel

                    BluetoothSocket socket;
                    synchronized (BarberNativePlugin.this) {
                        socket = printerSocket;
                    }
                    if (socket == null) {
                        rejectOnUi(c, "La impresora no está conectada");
                        return;
                    }
                    OutputStream out = socket.getOutputStream();
                    byte[] payload = buffer.toByteArray();
                    int offset = 0;
                    while (offset < payload.length) {
                        int len = Math.min(2048, payload.length - offset);
                        out.write(payload, offset, len);
                        offset += len;
                    }
                    out.flush();
                    JSObject result = new JSObject();
                    result.put("printed", true);
                    resolveOnUi(c, result);
                } catch (Exception e) {
                    closePrinterSocket();
                    rejectOnUi(c, "No se pudo imprimir. Revisa la impresora y vuelve a conectarla.");
                }
            }).start();
        });
    }

    // ---------------------------------------------------------------------
    // Respaldo: guardar archivo donde el usuario elija (SAF) y leer .db legacy
    // ---------------------------------------------------------------------

    private String pendingSaveContent;

    @PluginMethod
    public void saveTextFile(PluginCall call) {
        pendingSaveContent = call.getString("content", "");
        String fileName = call.getString("fileName", "barberpro-respaldo.json");
        String mimeType = call.getString("mimeType", "application/json");
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        startActivityForResult(call, intent, "saveTextFileResult");
    }

    @ActivityCallback
    private void saveTextFileResult(PluginCall call, ActivityResult result) {
        if (call == null) return;
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            call.reject("Cancelado");
            return;
        }
        Uri uri = result.getData().getData();
        try {
            OutputStream os = getContext().getContentResolver().openOutputStream(uri);
            if (os == null) throw new Exception("Sin flujo de salida");
            os.write((pendingSaveContent == null ? "" : pendingSaveContent).getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            JSObject r = new JSObject();
            r.put("saved", true);
            r.put("uri", uri.toString());
            call.resolve(r);
        } catch (Exception e) {
            call.reject("No se pudo guardar: " + e.getMessage());
        } finally {
            pendingSaveContent = null;
        }
    }

    @PluginMethod
    public void readSqliteTables(PluginCall call) {
        String base64 = call.getString("base64", "");
        if (base64 == null || base64.isEmpty()) {
            call.reject("Archivo vacío");
            return;
        }
        File tmp = new File(getContext().getCacheDir(), "legacy_backup.db");
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(bytes);
            fos.close();
            SQLiteDatabase db = SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            Cursor tc = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'android_%' AND name NOT LIKE 'sqlite_%'", null);
            List<String> tableNames = new ArrayList<>();
            while (tc.moveToNext()) tableNames.add(tc.getString(0));
            tc.close();
            JSONObject tablesObj = new JSONObject();
            for (String t : tableNames) {
                JSONArray rows = new JSONArray();
                Cursor rc = db.rawQuery("SELECT * FROM " + t, null);
                String[] cols = rc.getColumnNames();
                while (rc.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < cols.length; i++) {
                        try {
                            switch (rc.getType(i)) {
                                case Cursor.FIELD_TYPE_INTEGER:
                                    row.put(cols[i], rc.getLong(i));
                                    break;
                                case Cursor.FIELD_TYPE_FLOAT:
                                    row.put(cols[i], rc.getDouble(i));
                                    break;
                                case Cursor.FIELD_TYPE_STRING:
                                    row.put(cols[i], rc.getString(i));
                                    break;
                                case Cursor.FIELD_TYPE_BLOB:
                                    row.put(cols[i], Base64.encodeToString(rc.getBlob(i), Base64.DEFAULT));
                                    break;
                                default:
                                    row.put(cols[i], JSONObject.NULL);
                                    break;
                            }
                        } catch (Exception ignored) {
                            row.put(cols[i], JSONObject.NULL);
                        }
                    }
                    rows.put(row);
                }
                rc.close();
                tablesObj.put(t, rows);
            }
            db.close();
            tmp.delete();
            JSObject result = new JSObject();
            result.put("tables", tablesObj.toString());
            call.resolve(result);
        } catch (Exception e) {
            try { tmp.delete(); } catch (Exception ignored) {}
            call.reject("No se pudo leer la base de datos: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------------
    // Respaldo .zip de la version anterior (barberpro.db + auth_prefs + ...)
    // ---------------------------------------------------------------------

    @PluginMethod
    public void readBackupZip(PluginCall call) {
        String base64 = call.getString("base64", "");
        if (base64 == null || base64.isEmpty()) {
            call.reject("Archivo vacío");
            return;
        }
        File workDir = new File(getContext().getCacheDir(), "backup_zip_restore");
        deleteRecursive(workDir);
        workDir.mkdirs();
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes));
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File out = new File(workDir, entry.getName());
                if (entry.isDirectory()) {
                    out.mkdirs();
                    zis.closeEntry();
                    continue;
                }
                if (out.getParentFile() != null) out.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[4096];
                int len;
                while ((len = zis.read(buf)) > 0) fos.write(buf, 0, len);
                fos.close();
                zis.closeEntry();
            }
            zis.close();

            File dbFile = findFile(workDir, "barberpro.db");
            if (dbFile == null || !dbFile.exists()) {
                throw new Exception("No se encontró barberpro.db en el respaldo");
            }
            String tablesJson = readSqliteTablesFromFile(dbFile);

            File authFile = findFile(workDir, "auth_prefs.preferences_pb");
            String username = null;
            String passHash = null;
            if (authFile != null && authFile.exists()) {
                byte[] authBytes = readFileBytes(authFile);
                username = extractPrefString(authBytes, "username");
                passHash = extractPrefString(authBytes, "pass_hash");
            }

            File printerFile = findFile(workDir, "printer_prefs.xml");
            String printerName = null;
            String printerAddress = null;
            if (printerFile != null && printerFile.exists()) {
                String xml = new String(readFileBytes(printerFile), StandardCharsets.UTF_8);
                printerName = extractXmlString(xml, "last_printer_name");
                printerAddress = extractXmlString(xml, "last_printer_address");
            }

            File ticketFile = findFile(workDir, "ticket_prefs.preferences_pb");
            int paperWidth = 58;
            if (ticketFile != null && ticketFile.exists()) {
                byte[] tb = readFileBytes(ticketFile);
                String pw = extractPrefInt(tb, "paper_width_mm");
                if (pw != null) {
                    try { paperWidth = Integer.parseInt(pw); } catch (Exception ignored) {}
                }
            }

            deleteRecursive(workDir);

            JSObject result = new JSObject();
            result.put("tables", tablesJson);
            if (username != null) result.put("username", username);
            if (passHash != null) result.put("passHash", passHash);
            if (printerName != null) result.put("printerName", printerName);
            if (printerAddress != null) result.put("printerAddress", printerAddress);
            result.put("paperWidthMm", paperWidth);
            call.resolve(result);
        } catch (Exception e) {
            deleteRecursive(workDir);
            call.reject("No se pudo leer el respaldo: " + e.getMessage());
        }
    }

    private String readSqliteTablesFromFile(File dbFile) throws Exception {
        SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
        Cursor tc = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'android_%' AND name NOT LIKE 'sqlite_%'", null);
        List<String> tableNames = new ArrayList<>();
        while (tc.moveToNext()) tableNames.add(tc.getString(0));
        tc.close();
        JSONObject tablesObj = new JSONObject();
        for (String t : tableNames) {
            JSONArray rows = new JSONArray();
            Cursor rc = db.rawQuery("SELECT * FROM " + t, null);
            String[] cols = rc.getColumnNames();
            while (rc.moveToNext()) {
                JSONObject row = new JSONObject();
                for (int i = 0; i < cols.length; i++) {
                    try {
                        switch (rc.getType(i)) {
                            case Cursor.FIELD_TYPE_INTEGER:
                                row.put(cols[i], rc.getLong(i));
                                break;
                            case Cursor.FIELD_TYPE_FLOAT:
                                row.put(cols[i], rc.getDouble(i));
                                break;
                            case Cursor.FIELD_TYPE_STRING:
                                row.put(cols[i], rc.getString(i));
                                break;
                            case Cursor.FIELD_TYPE_BLOB:
                                row.put(cols[i], Base64.encodeToString(rc.getBlob(i), Base64.DEFAULT));
                                break;
                            default:
                                row.put(cols[i], JSONObject.NULL);
                                break;
                        }
                    } catch (Exception ignored) {
                        row.put(cols[i], JSONObject.NULL);
                    }
                }
                rows.put(row);
            }
            rc.close();
            tablesObj.put(t, rows);
        }
        db.close();
        return tablesObj.toString();
    }

    private File findFile(File dir, String name) {
        if (dir == null || !dir.exists()) return null;
        if (dir.isFile() && dir.getName().equals(name)) return dir;
        File[] children = dir.listFiles();
        if (children == null) return null;
        for (File f : children) {
            File r = findFile(f, name);
            if (r != null) return r;
        }
        return null;
    }

    private byte[] readFileBytes(File f) throws Exception {
        FileInputStream fis = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int len;
        while ((len = fis.read(buf)) > 0) bos.write(buf, 0, len);
        fis.close();
        return bos.toByteArray();
    }

    private int indexOf(byte[] data, byte[] pattern, int start) {
        for (int i = start; i <= data.length - pattern.length; i++) {
            boolean match = true;
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j]) { match = false; break; }
            }
            if (match) return i;
        }
        return -1;
    }

    private String extractPrefString(byte[] data, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        int idx = indexOf(data, keyBytes, 0);
        if (idx < 0) return null;
        int pos = idx + keyBytes.length;
        while (pos < data.length) {
            if (data[pos] == (byte) 0x3A) {
                pos++;
                int len = 0;
                int shift = 0;
                while (pos < data.length) {
                    int b = data[pos] & 0xFF;
                    len |= (b & 0x7F) << shift;
                    pos++;
                    if ((b & 0x80) == 0) break;
                    shift += 7;
                }
                if (pos + len <= data.length) {
                    return new String(data, pos, len, StandardCharsets.UTF_8);
                }
                return null;
            }
            pos++;
        }
        return null;
    }

    private String extractPrefInt(byte[] data, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        int idx = indexOf(data, keyBytes, 0);
        if (idx < 0) return null;
        int pos = idx + keyBytes.length;
        while (pos < data.length) {
            if (data[pos] == (byte) 0x18) {
                pos++;
                long val = 0;
                int shift = 0;
                while (pos < data.length) {
                    int b = data[pos] & 0xFF;
                    val |= (long) (b & 0x7F) << shift;
                    pos++;
                    if ((b & 0x80) == 0) break;
                    shift += 7;
                }
                return String.valueOf(val);
            }
            pos++;
        }
        return null;
    }

    private String extractXmlString(String xml, String name) {
        String tag = "name=\"" + name + "\"";
        int idx = xml.indexOf(tag);
        if (idx < 0) return null;
        int start = xml.indexOf(">", idx);
        if (start < 0) return null;
        int end = xml.indexOf("</string>", start);
        if (end < 0) return null;
        return xml.substring(start + 1, end);
    }

    private void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] c = f.listFiles();
            if (c != null) for (File x : c) deleteRecursive(x);
        }
        f.delete();
    }
}
