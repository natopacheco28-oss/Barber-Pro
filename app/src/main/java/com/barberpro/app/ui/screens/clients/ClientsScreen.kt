package com.barberpro.app.ui.screens.clients

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.ui.navigation.clientDetailRoute

@Composable
fun ClientsScreen(navController: NavController) {
    val vm: ClientsViewModel = viewModel()
    val clients by vm.clients.collectAsState()
    val query by vm.query.collectAsState()

    Scaffold(
        topBar = { TopBar(title = "Clientes") },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(Screen.NewClient.route) }) {
                Icon(Icons.Default.Add, "Nuevo cliente")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = query, onValueChange = { vm.setQuery(it) },
                label = { Text("Buscar por nombre o teléfono") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            if (clients.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("Sin clientes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clients) { c ->
                        ClientRow(c) { navController.navigate(clientDetailRoute(c.id)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientRow(client: ClientEntity, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            com.barberpro.app.ui.components.InitialsAvatar(client.fullName)
            Column(Modifier.weight(1f)) {
                Text(client.fullName, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
                Text(
                    client.phone.ifBlank { "Sin teléfono" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${client.visits} visitas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (client.points > 0) {
                    Surface(shape = MaterialTheme.shapes.small, color = com.barberpro.app.ui.theme.BpGold.copy(alpha = 0.16f)) {
                        Text(
                            "${client.points} pts",
                            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = com.barberpro.app.ui.theme.BpGold
                        )
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

