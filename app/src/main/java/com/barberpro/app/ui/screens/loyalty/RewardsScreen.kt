package com.barberpro.app.ui.screens.loyalty

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.RewardEntity
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch

@Composable
fun RewardsScreen(navController: NavController) {
    val vm: RewardsViewModel = viewModel()
    val rewards by vm.rewards.collectAsState()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("0") }
    var visits by remember { mutableStateOf("0") }

    Scaffold(topBar = { TopBar(title = "Recompensas", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = points, onValueChange = { points = it }, label = { Text("Puntos") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = visits, onValueChange = { visits = it }, label = { Text("Visitas") }, modifier = Modifier.weight(1f))
            }
            Button(onClick = { scope.launch { vm.add(name, points.toIntOrNull() ?: 0, visits.toIntOrNull() ?: 0); name = ""; points = "0"; visits = "0" } }, modifier = Modifier.fillMaxWidth()) { Text("Agregar recompensa") }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rewards) { r ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.name, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text("Puntos: ${r.pointsRequired}  Visitas: ${r.visitsRequired}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { scope.launch { vm.delete(r) } }) { Icon(Icons.Default.Delete, null) }
                        }
                    }
                }
            }
        }
    }
}