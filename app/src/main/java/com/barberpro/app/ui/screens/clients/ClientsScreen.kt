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
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(client.fullName, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(client.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${client.visits} visitas", style = MaterialTheme.typography.bodySmall)
        }
    }
}

