package com.barberpro.app.ui.screens.printers

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.printer.PrinterCharset
import com.barberpro.app.printer.PrinterDevice
import com.barberpro.app.printer.PrinterManager
import com.barberpro.app.printer.TicketPrinter
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrinterSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val pm = remember { PrinterManager(context) }
    val scope = rememberCoroutineScope()

    var bluetoothOn by remember { mutableStateOf(pm.isBluetoothEnabled) }
    var permissionsGranted by remember { mutableStateOf(pm.hasPermissions()) }
    var paired by remember { mutableStateOf(pm.pairedDevices()) }
    var discovered by remember { mutableStateOf(listOf<PrinterDevice>()) }
    var scanning by remember { mutableStateOf(false) }
    var connectingTo by remember { mutableStateOf<String?>(null) }
    var connectedTo by remember { mutableStateOf<PrinterDevice?>(null) }
    var status by remember { mutableStateOf("Sin conexión") }
    var charset by remember { mutableStateOf(pm.charset) }
    var message by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); message = null } }

    fun refreshDevices() {
        permissionsGranted = pm.hasPermissions()
        bluetoothOn = pm.isBluetoothEnabled
        paired = pm.pairedDevices()
    }

    // Solicitar permisos Bluetooth (Android 12+) o ubicación (Android 9-11, para discovery)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionsGranted = grants.values.all { it }
        if (permissionsGranted) {
            refreshDevices()
            message = "Permisos concedidos"
        } else {
            message = "Permisos denegados. La búsqueda Bluetooth no funcionará sin ellos."
        }
    }

    // Encender Bluetooth
    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshDevices()
        if (!pm.isBluetoothEnabled) message = "Bluetooth sigue apagado"
    }

    fun requestPermissions() {
        permissionLauncher.launch(PrinterManager.requiredPermissions())
    }

    fun ensurePermissionsThen(action: () -> Unit) {
        if (pm.hasPermissions()) action() else requestPermissions()
    }

    fun startScan() = ensurePermissionsThen {
        if (!pm.isBluetoothEnabled) {
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return@ensurePermissionsThen
        }
        discovered = emptyList()
        scanning = true
        val started = pm.startDiscovery(
            onDevice = { d ->
                // Evita duplicados; los emparejados ya se listan aparte.
                if (d.bonded || discovered.none { it.address == d.address }) {
                    if (!d.bonded) discovered = discovered + d
                }
            },
            onFinished = { scanning = false }
        )
        if (!started) {
            scanning = false
            message = "No se pudo iniciar la búsqueda. Revisa permisos y Bluetooth."
        }
    }

    fun connectTo(device: PrinterDevice) = ensurePermissionsThen {
        if (!pm.isBluetoothEnabled) {
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return@ensurePermissionsThen
        }
        connectingTo = device.address
        scope.launch {
            val ok = pm.connect(device.address, device)
            connectingTo = null
            if (ok) {
                connectedTo = device
                status = "Conectada a ${device.name}"
                message = "Impresora ${device.name} conectada"
            } else {
                status = "Error de conexión"
                message = "No se pudo conectar con ${device.name}"
            }
        }
    }

    // Al entrar: refresca estado y pide permisos si faltan
    LaunchedEffect(Unit) {
        refreshDevices()
        if (!permissionsGranted) requestPermissions()
        pm.lastPrinter()?.let {
            status = "Última impresora: ${it.name} (desconectada)"
        }
    }

    DisposableEffect(Unit) {
        onDispose { pm.stopDiscovery() }
    }

    Scaffold(
        topBar = { TopBar(title = "Impresoras", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Estado
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = if (connectedTo != null) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (connectedTo != null) Icons.Default.CheckCircle else Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = if (connectedTo != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (connectedTo != null) "Conectada" else "Estado: $status",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            when {
                                !bluetoothOn -> "Bluetooth apagado"
                                !permissionsGranted -> "Faltan permisos Bluetooth"
                                else -> "Impresoras térmicas ESC/POS · 58 mm y 80 mm"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Controles
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { ensurePermissionsThen {
                        enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    } },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(if (bluetoothOn) "Bluetooth: ON" else "Encender BT") }

                Button(
                    onClick = { startScan() },
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = !scanning
                ) {
                    Icon(Icons.Default.BluetoothSearching, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (scanning) "Buscando…" else "Buscar")
                }
            }

            if (!permissionsGranted) {
                OutlinedButton(
                    onClick = { requestPermissions() },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Conceder permisos Bluetooth") }
            }

            // Dispositivos emparejados
            Text(
                "Dispositivos emparejados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (paired.isEmpty()) {
                Text(
                    if (!permissionsGranted) "Sin permisos para listar dispositivos."
                    else "No hay dispositivos emparejados. Empareja tu impresora desde Ajustes de Android y vuelve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                paired.forEach { d ->
                    DeviceRow(d, connectingTo == d.address, connectedTo?.address == d.address) { connectTo(d) }
                }
            }

            // Dispositivos encontrados en la búsqueda
            if (scanning || discovered.isNotEmpty()) {
                Text(
                    "Dispositivos cercanos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (scanning && discovered.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Buscando impresoras cercanas…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                discovered.forEach { d ->
                    DeviceRow(d, connectingTo == d.address, connectedTo?.address == d.address) { connectTo(d) }
                }
            }

            HorizontalDivider()

            // Codificación del texto: corrige los acentos y la ñ en la nota.
            Text(
                "Acentos y símbolos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Si las letras con acento (á, é, í, ó, ú, ñ) salen raras al imprimir, cambia la codificación y prueba de nuevo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrinterCharset.values().forEach { c ->
                    FilterChip(
                        selected = charset == c,
                        onClick = {
                            charset = c
                            pm.charset = c
                            message = "Codificación: ${c.label}"
                        },
                        label = { Text(c.label) }
                    )
                }
            }

            HorizontalDivider()

            // Ticket de prueba
            Text(
                "Ticket de prueba",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                onClick = {
                    scope.launch {
                        val target = connectedTo ?: pm.lastPrinter()
                        if (target != null && !pm.isConnected) {
                            val ok = pm.connect(target.address, target)
                            if (ok) connectedTo = target
                        }
                        if (!pm.isConnected) {
                            message = "Conecta una impresora primero"
                            return@launch
                        }
                        val ticket = TicketPrinter.load(context)
                        TicketPrinter.printHeader(pm, ticket)
                        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                        TicketPrinter.printReceiptInfo(pm, "TICKET DE PRUEBA", "P-00001", DateUtils.today(), nowTime)
                        pm.printText("Impresora Bluetooth OK")
                        pm.printText("58 mm / 80 mm ESC/POS")
                        TicketPrinter.printFooter(pm, ticket)
                        pm.feed(2)
                        pm.cut()
                        message = "Ticket de prueba enviado"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Print, null)
                Spacer(Modifier.width(8.dp))
                Text("Imprimir ticket de prueba")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        pm.disconnect()
                        connectedTo = null
                        status = "Desconectada"
                        message = "Impresora desconectada"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = pm.isConnected || connectedTo != null
            ) { Text("Desconectar") }

            OutlinedButton(
                onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.TicketCustomization.route) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Personalizar ticket (logo, pie, IVA)") }
        }
    }
}

@Composable
private fun DeviceRow(
    device: PrinterDevice,
    connecting: Boolean,
    connected: Boolean,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), enabled = !connecting && !connected) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Bluetooth,
                contentDescription = null,
                tint = if (connected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(device.name, fontWeight = FontWeight.Medium)
                Text(
                    device.address + if (device.bonded) " · emparejada" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                connecting -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                connected -> Text("Conectada", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
                else -> Text("Conectar", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
