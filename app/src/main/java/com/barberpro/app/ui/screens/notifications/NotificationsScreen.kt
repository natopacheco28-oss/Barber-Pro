package com.barberpro.app.ui.screens.notifications

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.WhatsAppLogEntity
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch

@Composable
fun NotificationsScreen(navController: NavController) {
    val vm: NotificationsViewModel = viewModel()
    val logs by vm.logs.collectAsState()
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { TopBar(title = "Notificaciones", onBack = { navController.popBackStack() }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs) { log ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${log.type} - ${log.status}", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            Text("Cliente #${log.clientId}  Cita #${log.appointmentId ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (log.status != "SENT") {
                            TextButton(onClick = { scope.launch { vm.markSent(log) } }) { Text("Marcar enviado") }
                        }
                    }
                }
            }
        }
    }
}