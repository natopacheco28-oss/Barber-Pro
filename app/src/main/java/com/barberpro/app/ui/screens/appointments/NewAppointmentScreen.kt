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
            // Services multi-select
            Text("Servicios", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            services.forEach { s ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = s.id in vm.selectedServiceIds.value, onCheckedChange = {
                        val cur = vm.selectedServiceIds.value.toMutableSet()
                        if (it) cur.add(s.id) else cur.remove(s.id)
                        vm.selectedServiceIds.value = cur
                    })
                    Text("${s.name} - ${CurrencyFmt.format(s.price)} (${s.durationMinutes} min)")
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
            OutlinedTextField(value = vm.startTime.value, onValueChange = { vm.startTime.value = it }, label = { Text("Hora (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.observations.value, onValueChange = { vm.observations.value = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
            Text("Total: ${CurrencyFmt.format(vm.totalPrice)}  Duración: ${vm.totalDuration} min", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Button(onClick = { scope.launch { if (vm.save()) navController.popBackStack() else { /* conflict */ } } }, modifier = Modifier.fillMaxWidth()) { Text("Guardar cita") }
        }
    }
}