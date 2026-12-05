package com.barberpro.app.ui.screens.services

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
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.ui.navigation.serviceEditRoute
import com.barberpro.app.util.CurrencyFmt

@Composable
fun ServicesScreen(navController: NavController) {
    val vm: ServicesViewModel = viewModel()
    val services by vm.services.collectAsState()

    Scaffold(
        topBar = { TopBar(title = "Servicios") },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(Screen.NewService.route) }) {
                Icon(Icons.Default.Add, "Nuevo servicio")
            }
        }
    ) { padding ->
        if (services.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("Sin servicios", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(services) { s ->
                    Card(
                        onClick = { navController.navigate(serviceEditRoute(s.id)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (s.isActive) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Icon(
                                        Icons.Default.ContentCut,
                                        null,
                                        tint = if (s.isActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${s.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (s.category.isNotBlank() && s.category != "General") {
                                        Text("· ${s.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                Text(CurrencyFmt.format(s.price), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                if (!s.isActive) {
                                    Text("Inactivo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}