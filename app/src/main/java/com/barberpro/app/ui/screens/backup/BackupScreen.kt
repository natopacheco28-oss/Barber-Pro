package com.barberpro.app.ui.screens.backup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar

@Composable
fun BackupScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Respaldo y restauración", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Respaldo local disponible.", style = MaterialTheme.typography.bodyMedium)
            Text("La base de datos se almacena en el dispositivo. Use la exportación del sistema para copiar archivos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}