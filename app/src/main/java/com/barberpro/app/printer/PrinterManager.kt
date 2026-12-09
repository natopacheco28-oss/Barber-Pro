package com.barberpro.app.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

/** Dispositivo Bluetooth visible para la UI. */
data class PrinterDevice(
    val name: String,
    val address: String,
    val bonded: Boolean
)

/**
 * Gestor de impresoras térmicas Bluetooth ESC/POS (58 mm / 80 mm).
 *
 * - Permisos en tiempo de ejecución (Android 12+ exige BLUETOOTH_CONNECT / BLUETOOTH_SCAN).
 * - Lista de dispositivos emparejados y búsqueda (discovery) de dispositivos cercanos.
 * - Conexión en hilo de I/O con fallback al canal 1 (común en adaptadores chinos).
 * - Impresión ESC/POS: texto, alineación, negrita, logo raster (GS v 0) y corte.
 */
class PrinterManager(private val context: Context) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val PREFS = "printer_prefs"
        private const val KEY_ADDRESS = "last_printer_address"
        private const val KEY_NAME = "last_printer_name"

        /** Permisos que la pantalla debe solicitar antes de buscar/conectar. */
        fun requiredPermissions(): Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
            } else {
                // Android 9-11: el discovery requiere ubicación en tiempo de ejecución.
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }
    }

    private val adapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var socket: BluetoothSocket? = null
    private var out: OutputStream? = null
    private var discoveryReceiver: BroadcastReceiver? = null

    val isBluetoothEnabled: Boolean
        get() = try { adapter?.isEnabled == true } catch (e: SecurityException) { false }

    val isConnected: Boolean get() = try { socket?.isConnected == true } catch (e: Exception) { false }

    fun hasPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun hasScanPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED

    // ---------- Última impresora utilizada ----------

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun lastPrinter(): PrinterDevice? {
        val addr = prefs.getString(KEY_ADDRESS, null) ?: return null
        return PrinterDevice(prefs.getString(KEY_NAME, "") ?: "Impresora", addr, true)
    }

    private fun rememberPrinter(device: PrinterDevice) {
        prefs.edit().putString(KEY_ADDRESS, device.address).putString(KEY_NAME, device.name).apply()
    }

    // ---------- Dispositivos ----------

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<PrinterDevice> {
        if (!hasConnectPermission()) return emptyList()
        val a = adapter ?: return emptyList()
        return try {
            a.bondedDevices
                ?.map { PrinterDevice(it.name ?: "Dispositivo", it.address, true) }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    /**
     * Inicia la búsqueda de dispositivos cercanos. Devuelve false si no hay
     * permisos, Bluetooth apagado o el discovery no pudo iniciar.
     */
    @SuppressLint("MissingPermission")
    fun startDiscovery(
        onDevice: (PrinterDevice) -> Unit,
        onFinished: () -> Unit
    ): Boolean {
        val a = adapter ?: return false
        if (!hasScanPermission() || !hasConnectPermission()) return false
        try {
            if (!a.isEnabled) return false
        } catch (e: SecurityException) {
            return false
        }
        stopDiscovery()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val dev: BluetoothDevice? =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                            } else {
                                @Suppress("DEPRECATION")
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                            }
                        dev?.let {
                            onDevice(PrinterDevice(it.name ?: "Sin nombre", it.address, false))
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> onFinished()
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        discoveryReceiver = receiver

        return try {
            a.cancelDiscovery()
            a.startDiscovery()
        } catch (e: Exception) {
            stopDiscovery()
            false
        }
    }

    fun stopDiscovery() {
        try { adapter?.cancelDiscovery() } catch (_: Exception) {}
        discoveryReceiver?.let {
            try { context.unregisterReceiver(it) } catch (_: Exception) {}
        }
        discoveryReceiver = null
    }

    // ---------- Conexión ----------

    /** Abre y conecta un socket SPP; devuelve null si falla. */
    @SuppressLint("MissingPermission")
    private fun openSocket(dev: BluetoothDevice): BluetoothSocket? {
        return try {
            val s = dev.createRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            if (s.isConnected) s else null
        } catch (e: Exception) {
            null
        }
    }

    /** Fallback: algunos módulos solo responden al canal 1 (modo inseguro). */
    @SuppressLint("MissingPermission")
    private fun openSocketChannel1(dev: BluetoothDevice): BluetoothSocket? {
        return try {
            val m = dev.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val s = m.invoke(dev, 1) as BluetoothSocket
            s.connect()
            if (s.isConnected) s else null
        } catch (e: Exception) {
            null
        }
    }

    /** Conecta en segundo plano. Requiere BLUETOOTH_CONNECT en Android 12+. */
    @SuppressLint("MissingPermission")
    suspend fun connect(address: String, device: PrinterDevice? = null): Boolean =
        withContext(Dispatchers.IO) {
            val a = adapter ?: return@withContext false
            if (!hasConnectPermission()) return@withContext false
            disconnectInternal()
            try {
                a.cancelDiscovery()
                val dev = a.getRemoteDevice(address)
                var finalSocket = openSocket(dev)
                if (finalSocket == null) finalSocket = openSocketChannel1(dev)
                if (finalSocket != null) {
                    socket = finalSocket
                    out = finalSocket.outputStream
                    val resolved = device ?: PrinterDevice(
                        try { dev.name ?: "Impresora" } catch (_: SecurityException) { "Impresora" },
                        address,
                        true
                    )
                    rememberPrinter(resolved)
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        }

    fun disconnect() {
        stopDiscovery()
        disconnectInternal()
    }

    private fun disconnectInternal() {
        try { out?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        out = null
        socket = null
    }

    // ---------- Impresión ESC/POS ----------

    suspend fun printBytes(bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val o = out ?: return@withContext false
        try {
            o.write(bytes)
            o.flush()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun printText(text: String): Boolean =
        printBytes((text + "\n").toByteArray(Charsets.UTF_8))

    suspend fun feed(lines: Int = 3): Boolean =
        printBytes(ByteArray(lines.coerceIn(0, 20)) { 0x0A.toByte() })

    suspend fun cut(): Boolean = printBytes(byteArrayOf(0x1D, 0x56, 0x00))

    /** Reinicia la impresora y alinea (true = centrado). */
    suspend fun init(center: Boolean = true): Boolean =
        printBytes(byteArrayOf(0x1B, 0x40, 0x1B, 0x61, if (center) 0x01 else 0x00))

    suspend fun alignCenter(center: Boolean): Boolean =
        printBytes(byteArrayOf(0x1B, 0x61, if (center) 0x01 else 0x00))

    suspend fun bold(on: Boolean): Boolean =
        printBytes(byteArrayOf(0x1B, 0x45, if (on) 0x01 else 0x00))

    suspend fun doubleSize(on: Boolean): Boolean =
        printBytes(byteArrayOf(0x1D, 0x21, if (on) 0x11 else 0x00))

    /** ESC/POS: alineación de texto (0=izq, 1=centro, 2=der). */
    private fun alignBytes(center: Boolean): ByteArray =
        byteArrayOf(0x1B, 0x61, if (center) 0x01 else 0x00)

    /**
     * Imprime un logo como imagen raster ESC/POS (comando GS v 0).
     * Centra el logo con el comando de alineación y restaura la
     * alineación izquierda al terminar, para que el texto siguiente
     * salga igual que en la vista previa.
     * @param widthDots ancho máximo en puntos: 384 (58 mm) o 576 (80 mm).
     */
    suspend fun printLogo(bitmap: Bitmap, widthDots: Int): Boolean = withContext(Dispatchers.IO) {
        val o = out ?: return@withContext false
        try {
            val scaled = scaleForPrint(bitmap, widthDots)
            val h = scaled.height
            val raster = rasterize(scaled)
            val bytesPerRow = (scaled.width + 7) / 8
            val header = byteArrayOf(
                0x1D, 0x76, 0x30, 0x00,
                (bytesPerRow and 0xFF).toByte(), ((bytesPerRow shr 8) and 0xFF).toByte(),
                (h and 0xFF).toByte(), ((h shr 8) and 0xFF).toByte()
            )
            // 1) Centrar antes del logo
            o.write(alignBytes(center = true))
            o.write(header)
            o.write(raster)
            o.write(byteArrayOf(0x0A))
            // 2) Restaurar alineación izquierda para el texto siguiente
            o.write(alignBytes(center = false))
            o.flush()
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Convierte el logo a mapa de bits monocromo ESC/POS.
     *
     * La mayoría de los logos vienen con fondo transparente o blanco, pero
     * algunos negocios usan logotipos claros sobre fondo oscuro. Para que
     * siempre se impriman, se calcula el brillo medio del contenido opaco y
     * se invierte cuando el fondo es oscuro. Si aun así no hay píxeles que
     * imprimir, se usa la silueta de todo el contenido visible.
     */
    private fun rasterize(src: Bitmap): ByteArray {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val bytesPerRow = (w + 7) / 8
        val raster = ByteArray(bytesPerRow * h)
        val pixels = IntArray(w * h)
        try {
            src.getPixels(pixels, 0, w, 0, 0, src.width, src.height)
        } catch (_: Exception) {
            return raster
        }

        var lumSum = 0L
        var opaqueCount = 0
        for (p in pixels) {
            val alpha = (p ushr 24) and 0xFF
            if (alpha <= 24) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            lumSum += (r * 299 + g * 587 + b * 114) / 1000
            opaqueCount++
        }
        if (opaqueCount == 0) return raster

        // Fondo oscuro: el logotipo suele ser claro, así que se invierte.
        val invert = (lumSum / opaqueCount) < 110
        var marked = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = pixels[y * w + x]
                val alpha = (p ushr 24) and 0xFF
                if (alpha <= 24) continue
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val lum = (r * 299 + g * 587 + b * 114) / 1000
                val effective = if (invert) 255 - lum else lum
                if (effective < 170) {
                    val idx = y * bytesPerRow + (x / 8)
                    raster[idx] = (raster[idx].toInt() or (0x80 shr (x % 8))).toByte()
                    marked++
                }
            }
        }
        // Respaldo: si no se marcó nada, imprimir la silueta visible.
        if (marked == 0) {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val alpha = (pixels[y * w + x] ushr 24) and 0xFF
                    if (alpha > 24) {
                        val idx = y * bytesPerRow + (x / 8)
                        raster[idx] = (raster[idx].toInt() or (0x80 shr (x % 8))).toByte()
                    }
                }
            }
        }
        return raster
    }

    /**
     * Ajusta el bitmap al ancho imprimible sin recortarlo.
     * Si es más ancho que el papel se escala; si es más alto que el
     * ancho (cuadrado/logo grande) también se limita para que no
     * ocupe páginas enteras ni salga del papel.
     */
    private fun scaleForPrint(src: Bitmap, maxWidth: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        val maxH = maxWidth // límite cuadrado razonable
        val scale = minOf(maxWidth.toFloat() / w, maxH.toFloat() / h, 1f)
        if (scale >= 0.999f && w <= maxWidth) return src
        val nw = (w * scale).toInt().coerceAtLeast(1)
        val nh = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}
