package com.barberpro.app.ui.screens.printers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.BarberProApp
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.printer.PrinterManager
import com.barberpro.app.printer.TicketPrinter
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.LogoStore
import com.barberpro.app.util.TicketOptions
import com.barberpro.app.util.TicketPrefs
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TicketCustomizationScreen(navController: NavController) {
    val context = LocalContext.current
    val container = (context.applicationContext as BarberProApp).container
    val businessRepo = remember { BusinessRepository(container) }
    val pm = remember { PrinterManager(context) }
    val scope = rememberCoroutineScope()

    var business by remember { mutableStateOf<BusinessEntity?>(null) }
    var opts by remember { mutableStateOf<TicketOptions?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        business = businessRepo.get().firstOrNull() ?: BusinessEntity()
        opts = TicketPrefs.options(context).firstOrNull() ?: TicketOptions()
    }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); message = null } }

    val b = business ?: BusinessEntity()
    val o = opts ?: TicketOptions()

    // Fecha y hora reales para la vista previa y el ticket de prueba.
    val today = remember { DateUtils.today() }
    val nowTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    val logoBitmap = remember(b.logoPath) { LogoStore.loadScaled(b.logoPath, maxPx = 512) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val path = LogoStore.import(context, uri)
                    businessRepo.updateLogo(path)
                    business = (business ?: BusinessEntity()).copy(logoPath = path)
                    message = "Logo actualizado"
                } catch (e: Exception) {
                    message = "No se pudo guardar el logo: ${e.message}"
                }
            }
        }
    }

    fun update(newOpts: TicketOptions) {
        opts = newOpts
        scope.launch { TicketPrefs.save(context, newOpts) }
    }

    Scaffold(
        topBar = { TopBar(title = "Personalización de tickets", onBack = { navController.popBackStack() }) },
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
            Text("Vista previa del ticket", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Logo centrado (igual que en la impresión ESC/POS)
                    if (o.showLogo && logoBitmap != null) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Image(
                                bitmap = logoBitmap.asImageBitmap(),
                                contentDescription = "Logo del negocio",
                                modifier = Modifier.size(72.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Text(b.name.ifBlank { "Barber Pro" }, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    if (b.address.isNotBlank()) Text(b.address, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (b.phone.isNotBlank()) Text("Tel: ${b.phone}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (o.headerNote.isNotBlank()) Text(o.headerNote, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    HorizontalDivider()
                    Text("COMPROBANTE", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("Folio: V-00001", fontFamily = FontFamily.Monospace)
                    Text("Fecha: ${DateUtils.formatDateShort(today)}", fontFamily = FontFamily.Monospace)
                    Text("Hora: ${DateUtils.formatTime(nowTime)}", fontFamily = FontFamily.Monospace)
                    Text("Cliente: Juan Pérez", fontFamily = FontFamily.Monospace)
                    Text("Barbero: Carlos", fontFamily = FontFamily.Monospace)
                    HorizontalDivider()
                    Text("Corte clásico ........ $150.00", fontFamily = FontFamily.Monospace)
                    Text("Barba ............... $80.00", fontFamily = FontFamily.Monospace)
                    HorizontalDivider()
                    Text("Subtotal ............ $230.00", fontFamily = FontFamily.Monospace)
                    if (o.showTax) {
                        Text("IVA ${b.taxRate}% ............ ${CurrencyFmt.format(230.0 * b.taxRate / 100.0)}", fontFamily = FontFamily.Monospace)
                    }
                    Text(
                        "TOTAL ............... ${CurrencyFmt.format(230.0 + if (o.showTax) 230.0 * b.taxRate / 100.0 else 0.0)}",
                        fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
                    )
                    HorizontalDivider()
                    Text("Método: Efectivo", fontFamily = FontFamily.Monospace)
                    HorizontalDivider()
                    Text(b.name.ifBlank { "Barber Pro" }, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    if (b.address.isNotBlank()) Text(b.address, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (b.phone.isNotBlank()) Text("Tel: ${b.phone}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (b.whatsapp.isNotBlank() && b.whatsapp != b.phone) Text("WhatsApp: ${b.whatsapp}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (b.email.isNotBlank()) Text(b.email, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (o.footer.isNotBlank()) Text(o.footer, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }

            HorizontalDivider()

            // ---- Opciones ----
            Text("Opciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar logo en el ticket", Modifier.weight(1f))
                Switch(checked = o.showLogo, onCheckedChange = { update(o.copy(showLogo = it)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar línea de IVA", Modifier.weight(1f))
                Switch(checked = o.showTax, onCheckedChange = { update(o.copy(showTax = it)) })
            }

            Text("Ancho del papel", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = o.paperWidthMm == 58,
                    onClick = { update(o.copy(paperWidthMm = 58)) },
                    label = { Text("58 mm") }
                )
                FilterChip(
                    selected = o.paperWidthMm == 80,
                    onClick = { update(o.copy(paperWidthMm = 80)) },
                    label = { Text("80 mm") }
                )
            }

            OutlinedTextField(
                value = o.footer,
                onValueChange = { update(o.copy(footer = it)) },
                label = { Text("Mensaje final del ticket") },
                supportingText = { Text("Se imprime al final, después de los datos del negocio.") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = o.headerNote,
                onValueChange = { update(o.copy(headerNote = it)) },
                label = { Text("Nota superior (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            // ---- Logo ----
            Text("Logo del negocio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap.asImageBitmap(),
                        contentDescription = "Logo",
                        modifier = Modifier.size(64.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Surface(modifier = Modifier.size(64.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.height(40.dp)) {
                        Icon(Icons.Default.AddPhotoAlternate, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Elegir logo")
                    }
                    if (b.logoPath != null) {
                        TextButton(onClick = {
                            scope.launch {
                                businessRepo.updateLogo(null)
                                business = b.copy(logoPath = null)
                                message = "Logo quitado"
                            }
                        }, modifier = Modifier.height(40.dp)) { Text("Quitar") }
                    }
                }
            }
            Text(
                "El logo se imprime en el centro del ticket (ESC/POS raster).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            // ---- Acciones ----
            Button(
                onClick = {
                    scope.launch {
                        val target = pm.lastPrinter()
                        if (target != null && !pm.isConnected) {
                            val ok = pm.connect(target.address, target)
                            if (!ok) {
                                message = "No se pudo conectar. Ve a Impresoras."
                                return@launch
                            }
                        }
                        if (!pm.isConnected) {
                            message = "Conecta una impresora primero (pantalla Impresoras)."
                            return@launch
                        }
                        val ticket = TicketPrinter.load(context)
                        TicketPrinter.printHeader(pm, ticket)
                        TicketPrinter.printReceiptInfo(pm, "COMPROBANTE", "V-00001", today, nowTime)
                        pm.printText("Cliente: Juan Perez")
                        pm.printText("Barbero: Carlos")
                        pm.printText("--------------------------------")
                        pm.printText("Corte clasico ....... 150.00")
                        pm.printText("Barba ...............  80.00")
                        pm.printText("--------------------------------")
                        pm.printText("Subtotal ............ 230.00")
                        if (o.showTax) {
                            pm.printText("IVA ${b.taxRate}% ............ ${"%.2f".format(230.0 * b.taxRate / 100.0)}")
                        }
                        pm.bold(true)
                        pm.printText("TOTAL ............... ${"%.2f".format(230.0 + if (o.showTax) 230.0 * b.taxRate / 100.0 else 0.0)}")
                        pm.bold(false)
                        pm.printText("--------------------------------")
                        pm.printText("Metodo: Efectivo")
                        TicketPrinter.printFooter(pm, ticket)
                        pm.feed(2)
                        pm.cut()
                        message = "Ticket de prueba enviado (${o.paperWidthMm} mm)"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Print, null)
                Spacer(Modifier.width(8.dp))
                Text("Imprimir ticket de prueba")
            }

            OutlinedButton(
                onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.PrinterSettings.route) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Ir a impresoras Bluetooth") }

            Spacer(Modifier.height(16.dp))
        }
    }
}
