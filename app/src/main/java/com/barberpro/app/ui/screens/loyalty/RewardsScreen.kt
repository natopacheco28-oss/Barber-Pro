package com.barberpro.app.ui.screens.loyalty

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
import com.barberpro.app.data.local.entities.RewardEntity
import com.barberpro.app.ui.components.EmptyState
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(navController: NavController) {
    val vm: RewardsViewModel = viewModel()
    val rewards by vm.rewards.collectAsState()
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopBar(title = "Recompensas", onBack = { navController.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showForm = true }) { Icon(Icons.Default.Add, "Agregar recompensa") }
        }
    ) { padding ->
        if (rewards.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState("Sin recompensas. Toca + para crear la primera.", icon = Icons.Default.CardGiftcard)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(rewards, key = { it.id }) { r ->
                    RewardCard(reward = r, onDelete = { vm.delete(r) })
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showForm) {
        RewardFormDialog(
            onDismiss = { showForm = false },
            onSave = { name, points, visits ->
                vm.add(name, points, visits)
                showForm = false
            }
        )
    }
}

@Composable
private fun RewardCard(reward: RewardEntity, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = MaterialTheme.shapes.small, color = BpGold.copy(alpha = 0.16f), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.CardGiftcard, null, tint = BpGold) }
                }
                Column(Modifier.weight(1f)) {
                    Text(reward.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    if (reward.description.isNotBlank()) {
                        Text(reward.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (reward.isActive) Color(0xFF20A675).copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Text(
                        if (reward.isActive) "Disponible" else "Inactiva",
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (reward.isActive) Color(0xFF20A675) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (reward.pointsRequired > 0) RequirementChip("${reward.pointsRequired} puntos")
                if (reward.visitsRequired > 0) RequirementChip("${reward.visitsRequired} visitas")
                if (reward.spentRequired > 0) RequirementChip("$${reward.spentRequired.toInt()} gastados")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar recompensa") },
            text = { Text("Se eliminará «${reward.name}» del catálogo.") },
            confirmButton = {
                TextButton(onClick = { onDelete(); confirmDelete = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Eliminar")
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun RequirementChip(text: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RewardFormDialog(onDismiss: () -> Unit, onSave: (String, Int, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("0") }
    var visits by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva recompensa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = false },
                    label = { Text("Nombre *") },
                    isError = error,
                    supportingText = { if (error) Text("El nombre es obligatorio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = points, onValueChange = { points = it.filter { c -> c.isDigit() } }, label = { Text("Puntos requeridos") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = visits, onValueChange = { visits = it.filter { c -> c.isDigit() } }, label = { Text("Visitas requeridas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { error = true; return@TextButton }
                onSave(name.trim(), points.toIntOrNull() ?: 0, visits.toIntOrNull() ?: 0)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
