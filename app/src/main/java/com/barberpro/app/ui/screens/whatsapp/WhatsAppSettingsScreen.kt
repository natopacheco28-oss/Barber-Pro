package com.barberpro.app.ui.screens.whatsapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar

@Composable
fun WhatsAppSettingsScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Configuración WhatsApp", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Los mensajes se envían manualmente mediante WhatsApp oficial.", style = MaterialTheme.typography.bodyMedium)
            Text("Plantilla de confirmación y recordatorio configuradas automáticamente.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Código de país: +52 (México).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}