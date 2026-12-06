package com.barberpro.app.ui.screens.barbers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.ui.components.EmptyState
import com.barberpro.app.ui.components.InitialsAvatar
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpSuccess
import com.barberpro.app.util.CurrencyFmt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarbersScreen(navController: NavController) {
    val vm: BarbersViewModel = viewModel()
    val barbers by vm.barbers.collectAsState()
    val activeCount by vm.activeCount.collectAsState()
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<BarberEntity?>(null) } // null = cerrado, id=0 = nuevo
    var showDelete by remember { mutableStateOf<BarberEntity?>(null) }

    Scaffold(
        topBar = { TopBar(title = "Barberos", onBack = { navController.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = BarberEntity(name = "") }) {
                Icon(Icons.Default.Add, "Agregar barbero")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            // Contador de activos
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.ContentCut, null, tint = MaterialTheme.colorScheme.onPrimary) }
                    }
                    Column {
                        Text("$activeCount activos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${barbers.size} en el equipo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (barbers.isEmpty()) {
                EmptyState("Sin barberos registrados. Toca + para agregar.", icon = Icons.Default.ContentCut)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(barbers, key = { it.id }) { b ->
                        BarberCard(
                            barber = b,
                            stats = vm.statsFor(b.id),
                            onEdit = { editing = b },
                            onToggle = { vm.toggleActive(b) },
                            onDelete = { showDelete = b }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    // ── Modal de alta/edición ──
    editing?.let { b ->
        BarberFormDialog(
            initial = b,
            onDismiss = { editing = null },
            onSave = { vm.save(it); editing = null }
        )
    }

    // ── Confirmación de eliminación ──
    showDelete?.let { b ->
        AlertDialog(
            onDismissRequest = { showDelete = null },
            title = { Text("Eliminar barbero") },
            text = { Text("Se eliminará a ${b.name} del equipo. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = { vm.delete(b); showDelete = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { showDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun BarberCard(
    barber: BarberEntity,
    stats: BarbersViewModel.BarberStats,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (barber.isActive) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InitialsAvatar(
                    barber.name,
                    background = if (barber.isActive) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.outlineVariant
                )
                Column(Modifier.weight(1f)) {
                    Text(barber.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (barber.phone.isNotBlank()) {
                        Text(barber.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (barber.specialties.isNotBlank()) {
                        Text(barber.specialties, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (barber.commissionValue > 0) {
                        Text(
                            if (barber.commissionType == "PERCENT") "Comisión: ${barber.commissionValue}%" else "Comisión: ${CurrencyFmt.format(barber.commissionValue)} por corte",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                // Estado activo
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (barber.isActive) BpSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Text(
                        if (barber.isActive) "Activo" else "Inactivo",
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (barber.isActive) BpSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Métricas reales
            if (stats.finished > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("${stats.finished} citas", Modifier.weight(1f))
                    MetricPill(CurrencyFmt.format(stats.revenue), Modifier.weight(1f))
                }
            } else {
                Text(
                    "Sin citas finalizadas aún",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onEdit) { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Editar") }
                TextButton(onClick = onToggle) {
                    Icon(if (barber.isActive) Icons.Default.ToggleOff else Icons.Default.ToggleOn, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (barber.isActive) "Desactivar" else "Activar")
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun MetricPill(text: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(
            text,
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun BarberFormDialog(
    initial: BarberEntity,
    onDismiss: () -> Unit,
    onSave: (BarberEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var specialties by remember { mutableStateOf(initial.specialties) }
    var active by remember { mutableStateOf(initial.isActive) }
    var commissionType by remember { mutableStateOf(initial.commissionType) }
    var commissionValue by remember { mutableStateOf(if (initial.commissionValue == 0.0) "" else initial.commissionValue.toString().removeSuffix(".0")) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nuevo barbero" else "Editar barbero") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = false },
                    label = { Text("Nombre *") },
                    isError = error,
                    supportingText = { if (error) Text("El nombre es obligatorio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialties, onValueChange = { specialties = it }, label = { Text("Especialidades") }, modifier = Modifier.fillMaxWidth())
                Text("Comisión", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = commissionType == "PERCENT",
                        onClick = { commissionType = "PERCENT" },
                        label = { Text("Porcentaje %") }
                    )
                    FilterChip(
                        selected = commissionType == "FIXED",
                        onClick = { commissionType = "FIXED" },
                        label = { Text("Fijo por corte") }
                    )
                }
                OutlinedTextField(
                    value = commissionValue,
                    onValueChange = { commissionValue = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (commissionType == "PERCENT") "Comisión (%)" else "Comisión por corte ($)") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Activo", Modifier.weight(1f))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { error = true; return@TextButton }
                onSave(
                    initial.copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        specialties = specialties.trim(),
                        isActive = active,
                        commissionType = commissionType,
                        commissionValue = commissionValue.toDoubleOrNull() ?: 0.0
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
