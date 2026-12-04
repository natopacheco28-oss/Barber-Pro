package com.barberpro.app.ui.screens.printers

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar

@Composable
fun PrinterSettingsScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Impresoras", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Configuración de impresoras térmicas Bluetooth.", style = MaterialTheme.typography.bodyMedium)
            Text("Anchos soportados: 58 mm y 80 mm.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("La conexión Bluetooth se gestiona desde los ajustes del sistema.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.TicketCustomization.route) }, modifier = Modifier.fillMaxWidth()) { Text("Personalizar ticket") }
        }
    }
}