package com.barberpro.app.ui.screens.appointments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.InitialsAvatar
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
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selector de cliente: sugerencias al escribir, sin lista completa.
            Text("Cliente", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            val clientQuery by vm.clientQuery.collectAsState()
            val clientSuggestions by vm.clientSuggestions.collectAsState()
            val selectedClient = clients.firstOrNull { it.id == vm.selectedClientId.value }
            OutlinedTextField(
                value = selectedClient?.fullName ?: clientQuery,
                onValueChange = { vm.onClientQueryChange(it) },
                label = { Text("Escribe el nombre o teléfono") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                when {
                    selectedClient != null -> "Cliente: ${selectedClient.fullName}"
                    clientQuery.isNotBlank() && clientSuggestions.isEmpty() ->
                        "Sin coincidencias. Regístralo primero desde Clientes."
                    else -> "Las coincidencias aparecen mientras escribes."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (selectedClient != null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            clientSuggestions.forEach { c ->
                Card(
                    onClick = { vm.selectClient(c) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InitialsAvatar(c.fullName)
                        Column(Modifier.weight(1f)) {
                            Text(c.fullName, fontWeight = FontWeight.SemiBold)
                            Text(
                                c.phone.ifBlank { "Sin teléfono" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.AddCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            // Servicios: sugerencia que despliega la lista en columna, con
            // checkboxes y scroll interno. Así no se llena la pantalla.
            Text("Servicios", fontWeight = FontWeight.SemiBold)
            var servicesExpanded by remember { mutableStateOf(false) }
            val selectedServiceNames = services
                .filter { it.id in vm.selectedServiceIds.value }
                .joinToString(", ") { it.name }
            Card(
                onClick = { servicesExpanded = !servicesExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            selectedServiceNames.ifBlank { "Seleccionar servicios" },
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (selectedServiceNames.isBlank()) "${services.size} servicios disponibles"
                            else "${vm.selectedServiceIds.value.size} seleccionados · ${CurrencyFmt.format(vm.totalPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        if (servicesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (servicesExpanded) "Cerrar lista" else "Abrir lista"
                    )
                }
            }
            if (services.isEmpty()) {
                Text(
                    "No hay servicios activos. Créalos desde Servicios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (servicesExpanded) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        services.forEachIndexed { index, s ->
                            val selected = s.id in vm.selectedServiceIds.value
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val cur = vm.selectedServiceIds.value.toMutableSet()
                                        if (!cur.add(s.id)) cur.remove(s.id)
                                        vm.selectedServiceIds.value = cur
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = {
                                        val cur = vm.selectedServiceIds.value.toMutableSet()
                                        if (!cur.add(s.id)) cur.remove(s.id)
                                        vm.selectedServiceIds.value = cur
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${s.durationMinutes} min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    CurrencyFmt.format(s.price),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (index < services.lastIndex) HorizontalDivider()
                        }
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