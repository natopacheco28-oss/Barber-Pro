package com.barberpro.app.ui.screens.appointments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.WhatsAppLogEntity
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.WhatsAppRepository
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.StatusChip
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.NotificationHelper
import com.barberpro.app.util.WhatsAppHelper
import com.barberpro.app.util.WhatsAppTemplates
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private val WhatsAppGreen = Color(0xFF25D366)

@Composable
fun AppointmentDetailScreen(navController: NavController, appointmentId: Long) {
    val context = LocalContext.current
    val vm: AppointmentDetailViewModel = viewModel(
        factory = AppointmentDetailViewModelFactory(appointmentId, context)
    )
    val appt by vm.appointment.collectAsState()
    val client by vm.client.collectAsState()
    val services by vm.services.collectAsState()
    val scope = rememberCoroutineScope()
    val businessName = remember { mutableStateOf("Barber Pro") }
    val businessAddress = remember { mutableStateOf("") }
    val businessContact = remember { mutableStateOf("") }
    var printMessage by remember { mutableStateOf<String?>(null) }

    // Plantillas de WhatsApp (DataStore)
    var templates by remember { mutableStateOf<WhatsAppTemplates.Templates?>(null) }
    LaunchedEffect(Unit) { WhatsAppTemplates.templates(context).collect { templates = it } }

    // Flujo WhatsApp: preparar → abrir → confirmación manual del usuario
    var waAction by remember { mutableStateOf<String?>(null) } // CONFIRMATION | REMINDER | CHAT
    var pendingLogId by remember { mutableStateOf<Long?>(null) }
    var askSent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
        val business = BusinessRepository(container).get().firstOrNull()
        businessName.value = business?.name ?: "Barber Pro"
        businessAddress.value = business?.address?.trim().orEmpty()
        businessContact.value = listOfNotNull(
            business?.phone?.trim()?.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            business?.whatsapp?.trim()?.takeIf { it.isNotBlank() && it != business?.phone?.trim() }?.let { "WhatsApp: $it" }
        ).joinToString("  ·  ")
    }

    Scaffold(topBar = { TopBar(title = "Detalle de cita", onBack = { navController.popBackStack() }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val a = appt
            if (a == null) {
                Text("Cargando...")
            } else {
                // Tarjeta de estado
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                client?.fullName ?: "Cliente #${a.clientId}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val phone = client?.phone ?: ""
                            if (phone.isNotBlank()) {
                                Text("Tel: $phone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusChip(a.status)
                    }
                }

                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailRow("Servicios", services.joinToString { it.name })
                        DetailRow("Fecha", a.date)
                        DetailRow("Horario", "${a.startTime} - ${a.endTime}")
                        DetailRow("Duración", "${a.durationMinutes} min")
                        DetailRow("Precio", CurrencyFmt.format(a.price))
                        if (a.discount > 0) DetailRow("Descuento", CurrencyFmt.format(a.discount))
                        if (a.observations.isNotBlank()) DetailRow("Obs.", a.observations)
                    }
                }

                // Acciones de estado
                SectionHeader("Estado de la cita")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { vm.confirm() }, modifier = Modifier.weight(1f)) { Text("Confirmar", maxLines = 1) }
                    OutlinedButton(onClick = { vm.start() }, modifier = Modifier.weight(1f)) { Text("Iniciar", maxLines = 1) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { vm.finish() }, modifier = Modifier.weight(1f)) { Text("Finalizar", maxLines = 1) }
                    OutlinedButton(onClick = { vm.noShow() }, modifier = Modifier.weight(1f)) { Text("No asistió", maxLines = 1) }
                    OutlinedButton(
                        onClick = { vm.cancel() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Cancelar", maxLines = 1) }
                }

                // WhatsApp con plantillas reales
                SectionHeader("WhatsApp", "Los mensajes se envían manualmente desde WhatsApp")
                val serviceNames = services.joinToString { it.name }
                val clientName = client?.fullName ?: ""
                val phone = client?.phone ?: ""

                Button(
                    onClick = {
                        waAction = "CONFIRMATION"
                        askSent = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                ) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Confirmar cita por WhatsApp") }

                Button(
                    onClick = {
                        waAction = "REMINDER"
                        askSent = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                ) { Icon(Icons.Default.Notifications, null); Spacer(Modifier.width(6.dp)); Text("Recordar cita por WhatsApp") }

                OutlinedButton(
                    onClick = {
                        waAction = "CHAT"
                        askSent = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Default.Chat, null, tint = WhatsAppGreen); Spacer(Modifier.width(6.dp)); Text("Abrir conversación") }

                printMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                if (askSent && waAction != null) {
                    AlertDialog(
                        onDismissRequest = { askSent = false; waAction = null },
                        title = { Text("Enviar por WhatsApp") },
                        text = {
                            Text(
                                if (phone.isBlank())
                                    "Este cliente no tiene teléfono registrado. Agrégalo desde su ficha de cliente."
                                else
                                    "Se abrirá WhatsApp con el mensaje preparado. Tú pulsas ENVIAR manualmente; la app no puede comprobar el envío."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                enabled = phone.isNotBlank(),
                                onClick = {
                                    val action = waAction ?: "CHAT"
                                    val template = when (action) {
                                        "CONFIRMATION" -> templates?.confirmation ?: WhatsAppTemplates.DEFAULT_CONFIRMATION
                                        "REMINDER" -> templates?.reminder ?: WhatsAppTemplates.DEFAULT_REMINDER
                                        else -> ""
                                    }
                                    val vars = mapOf(
                                        WhatsAppTemplates.VAR_CLIENTE to clientName,
                                        WhatsAppTemplates.VAR_NEGOCIO to businessName.value,
                                        WhatsAppTemplates.VAR_FECHA to a.date,
                                        WhatsAppTemplates.VAR_HORA to a.startTime,
                                        WhatsAppTemplates.VAR_SERVICIO to serviceNames,
                                        WhatsAppTemplates.VAR_BARBERO to "",
                                        WhatsAppTemplates.VAR_PRECIO to CurrencyFmt.format(a.price),
                                        WhatsAppTemplates.VAR_TELEFONO to phone
                                    )
                                    val msg = if (action == "CHAT") "¡Hola, $clientName! 👋" else WhatsAppTemplates.render(template, vars)
                                    scope.launch {
                                        try {
                                            val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
                                            val logId = WhatsAppRepository(container).insert(
                                                WhatsAppLogEntity(
                                                    clientId = a.clientId,
                                                    appointmentId = a.id,
                                                    type = if (action == "REMINDER") "REMINDER" else "CONFIRMATION",
                                                    status = "PREPARED"
                                                )
                                            )
                                            pendingLogId = logId
                                        } catch (_: Exception) { }
                                        WhatsAppHelper.openWhatsApp(context, phone, msg)
                                        NotificationHelper.log(
                                            context, "WHATSAPP",
                                            if (action == "REMINDER") "Recordatorio preparado" else "Confirmación preparada",
                                            "Cliente: $clientName",
                                            appointmentId = a.id, clientId = a.clientId
                                        )
                                        printMessage = "Mensaje preparado. Envíalo desde WhatsApp."
                                    }
                                    askSent = false
                                    waAction = null
                                }
                            ) { Text("Abrir WhatsApp") }
                        },
                        dismissButton = {
                            TextButton(onClick = { askSent = false; waAction = null }) { Text("Cancelar") }
                        }
                    )
                }

                // Confirmación manual posterior: el usuario declara que envió
                if (pendingLogId != null && printMessage == "Mensaje preparado. Envíalo desde WhatsApp.") {
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("¿Enviaste el mensaje?", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = {
                                scope.launch {
                                    try {
                                        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
                                        WhatsAppRepository(container).markSent(pendingLogId ?: 0L)
                                    } catch (_: Exception) { }
                                    NotificationHelper.log(
                                        context, "WHATSAPP",
                                        "Envío confirmado por el usuario",
                                        "Cliente: $clientName",
                                        appointmentId = a.id, clientId = a.clientId
                                    )
                                    printMessage = "Marcado como enviado. Recuerda: la app no verifica el envío real."
                                    pendingLogId = null
                                }
                            }) { Text("Sí") }
                            TextButton(onClick = { pendingLogId = null }) { Text("No") }
                        }
                    }
                }

                // Imprimir
                SectionHeader("Comprobante")
                OutlinedButton(onClick = {
                    scope.launch {
                        val printer = com.barberpro.app.printer.PrinterManager(context)
                        val target = printer.lastPrinter()
                        val ok = when {
                            printer.isConnected -> true
                            target != null -> printer.connect(target.address, target)
                            else -> false
                        }
                        if (!ok) {
                            printMessage = "Sin impresora conectada. Configúrala en Más › Impresoras."
                            return@launch
                        }
                        printer.init(center = false)
                        printer.alignCenter(true)
                        printer.bold(true)
                        printer.printText(businessName.value)
                        printer.bold(false)
                        if (businessAddress.value.isNotBlank()) printer.printText(businessAddress.value)
                        if (businessContact.value.isNotBlank()) printer.printText(businessContact.value)
                        printer.alignCenter(false)
                        printer.printText("CITA #${a.id}")
                        printer.printText("--------------------------------")
                        printer.printText("Cliente: ${client?.fullName ?: "-"}")
                        printer.printText("Servicios: $serviceNames")
                        printer.printText("Fecha: ${a.date}")
                        printer.printText("Hora: ${a.startTime} - ${a.endTime}")
                        printer.printText("--------------------------------")
                        printer.bold(true)
                        printer.printText("TOTAL: ${CurrencyFmt.format(a.price)}")
                        printer.bold(false)
                        printer.printText("--------------------------------")
                        printer.printText("powered by Nathanael Pacheco")
                        printer.printText("986 110 7921 - Sistemas a tu medida")
                        printer.feed(2)
                        printer.cut()
                        printMessage = "Ticket enviado a la impresora"
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Print, null); Spacer(Modifier.width(6.dp)); Text("Imprimir cita") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(0.65f)
        )
    }
}
