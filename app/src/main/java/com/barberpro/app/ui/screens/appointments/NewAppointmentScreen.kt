package com.barberpro.app.ui.screens.appointments

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAppointmentScreen(navController: NavController) {
    val vm: NewAppointmentViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val clients by vm.clients.collectAsState()
    val services by vm.services.collectAsState()
    val barbers by vm.barbers.collectAsState()

    Scaffold(topBar = { TopBar(title = "Nueva cita", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Client selector
            Text("Cliente", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            var clientExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = clientExpanded, onExpandedChange = { clientExpanded = it }) {
                OutlinedTextField(
                    value = clients.firstOrNull { it.id == vm.selectedClientId.value }?.fullName ?: "",
                    onValueChange = {}, readOnly = true, label = { Text("Seleccionar cliente") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = clientExpanded, onDismissRequest = { clientExpanded = false }) {
                    clients.forEach { c ->
                        DropdownMenuItem(text = { Text(c.fullName) }, onClick = { vm.selectedClientId.value = c.id; clientExpanded = false })
                    }
                }
            }
            // Services multi-select: la lista se abre al tocar, no ocupa la pantalla
            Text("Servicios", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            var servicesExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = servicesExpanded, onExpandedChange = { servicesExpanded = it }) {
                OutlinedTextField(
                    value = services.filter { it.id in vm.selectedServiceIds.value }.joinToString(", ") { it.name },
                    onValueChange = {}, readOnly = true, label = { Text("Seleccionar servicios") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = servicesExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = servicesExpanded, onDismissRequest = { servicesExpanded = false }) {
                    services.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("${s.name} - ${CurrencyFmt.format(s.price)} (${s.durationMinutes} min)") },
                            leadingIcon = { Checkbox(checked = s.id in vm.selectedServiceIds.value, onCheckedChange = null) },
                            onClick = {
                                val cur = vm.selectedServiceIds.value.toMutableSet()
                                if (!cur.add(s.id)) cur.remove(s.id)
                                vm.selectedServiceIds.value = cur
                            }
                        )
                    }
                }
            }
            // Barber selector
            Text("Barbero", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            var barberExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = barberExpanded, onExpandedChange = { barberExpanded = it }) {
                OutlinedTextField(
                    value = barbers.firstOrNull { it.id == vm.selectedBarberId.value }?.name ?: "",
                    onValueChange = {}, readOnly = true, label = { Text("Seleccionar barbero") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = barberExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = barberExpanded, onDismissRequest = { barberExpanded = false }) {
                    barbers.forEach { b ->
                        DropdownMenuItem(text = { Text(b.name) }, onClick = { vm.selectedBarberId.value = b.id; barberExpanded = false })
                    }
                }
            }
            OutlinedTextField(value = vm.date.value, onValueChange = { vm.date.value = it }, label = { Text("Fecha (yyyy-MM-dd)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = vm.startTime.value,
                onValueChange = { vm.startTime.value = it },
                label = { Text("Hora (ej. 6:05 PM)") },
                supportingText = {
                    val shown = com.barberpro.app.util.DateUtils.formatTime(vm.startTime.value)
                    Text("Se guarda como $shown")
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = vm.observations.value, onValueChange = { vm.observations.value = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())

            // Resumen de precio y duración con explicación
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text(CurrencyFmt.format(vm.totalPrice), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Duración", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text("${vm.totalDuration} min", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    Text(
                        "La duración es la suma de los servicios seleccionados. Sin tiempo extra entre citas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            vm.error.value?.let { msg ->
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        msg,
                        Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        // Red de seguridad: un dato raro nunca debe cerrar la app.
                        val saved = try {
                            vm.save()
                        } catch (e: Exception) {
                            vm.error.value = "No se pudo guardar la cita: ${e.message ?: "error desconocido"}"
                            false
                        }
                        if (saved) navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Guardar cita")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}