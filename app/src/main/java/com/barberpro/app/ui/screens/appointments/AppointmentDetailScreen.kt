package com.barberpro.app.ui.screens.appointments

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.WhatsAppHelper
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@Composable
fun AppointmentDetailScreen(navController: NavController, appointmentId: Long) {
    val vm: AppointmentDetailViewModel = viewModel(factory = AppointmentDetailViewModelFactory(appointmentId, navController.context as android.content.Context))
    val appt by vm.appointment.collectAsState()
    val client by vm.client.collectAsState()
    val services by vm.services.collectAsState()
    val context = navController.context
    val scope = rememberCoroutineScope()
    val businessName = remember { mutableStateOf("Barber Pro") }
    var printMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
        businessName.value = BusinessRepository(container).get().firstOrNull()?.name ?: "Barber Pro"
    }

    Scaffold(topBar = { TopBar(title = "Detalle de cita", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (appt == null) {
                Text("Cargando...")
            } else {
                val a = appt!!
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Cliente: ${client?.fullName ?: a.clientId}", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text("Tel: ${client?.phone ?: ""}")
                        Text("Servicios: ${services.joinToString { it.name }}")
                        Text("Fecha: ${a.date}")
                        Text("Hora: ${a.startTime} - ${a.endTime}")
                        Text("Precio: ${CurrencyFmt.format(a.price)}")
                        Text("Estado: ${a.status}")
                        if (a.observations.isNotBlank()) Text("Obs: ${a.observations}")
                    }
                }
                // Status actions
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { vm.confirm() }, modifier = Modifier.weight(1f)) { Text("Confirmar") }
                    Button(onClick = { vm.start() }, modifier = Modifier.weight(1f)) { Text("Iniciar") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { vm.finish() }, modifier = Modifier.weight(1f)) { Text("Finalizar") }
                    OutlinedButton(onClick = { vm.cancel() }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                }
                // WhatsApp buttons
                val serviceNames = services.joinToString { it.name }
                val clientName = client?.fullName ?: ""
                val phone = client?.phone ?: ""
                Button(onClick = {
                    val msg = WhatsAppHelper.confirmationMessage(clientName, businessName.value, serviceNames, a.date, a.startTime, "Barbero")
                    WhatsAppHelper.openWhatsApp(context, phone, msg)
                    scope.launch {
                        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
                        com.barberpro.app.data.repository.WhatsAppRepository(container).insert(
                            com.barberpro.app.data.local.entities.WhatsAppLogEntity(clientId = a.clientId, appointmentId = a.id, type = "CONFIRMATION", status = "PREPARED")
                        )
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Notificar cita al cliente") }
                Button(onClick = {
                    val msg = WhatsAppHelper.reminderMessage(clientName, businessName.value, serviceNames, a.date, a.startTime)
                    WhatsAppHelper.openWhatsApp(context, phone, msg)
                    scope.launch {
                        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
                        com.barberpro.app.data.repository.WhatsAppRepository(container).insert(
                            com.barberpro.app.data.local.entities.WhatsAppLogEntity(clientId = a.clientId, appointmentId = a.id, type = "REMINDER", status = "PREPARED")
                        )
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Recordar cita al cliente") }
                // Mark sent option
                Text("Después de enviar en WhatsApp, marque como enviado desde Notificaciones.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.Payments.route) }, modifier = Modifier.weight(1f)) { Text("Registrar pago") }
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
                            printer.init(center = true)
                            printer.bold(true)
                            printer.printText(businessName.value)
                            printer.bold(false)
                            printer.printText("CITA #${a.id}")
                            printer.printText("--------------------------------")
                            printer.printText("Cliente: ${client?.fullName ?: "-"}")
                            printer.printText("Servicios: $serviceNames")
                            printer.printText("Fecha: ${a.date}")
                            printer.printText("Hora: ${a.startTime} - ${a.endTime}")
                            printer.printText("Estado: ${a.status}")
                            printer.printText("--------------------------------")
                            printer.bold(true)
                            printer.printText("TOTAL: ${CurrencyFmt.format(a.price)}")
                            printer.bold(false)
                            printer.feed(2)
                            printer.cut()
                            printMessage = "Ticket enviado a la impresora"
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Imprimir") }
                }
                printMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}