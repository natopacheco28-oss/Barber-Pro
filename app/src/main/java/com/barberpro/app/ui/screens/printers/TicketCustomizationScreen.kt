package com.barberpro.app.ui.screens.printers

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar

@Composable
fun TicketCustomizationScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Personalización de tickets", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Configura el contenido del ticket: nombre, dirección, teléfono, mensaje de agradecimiento.", style = MaterialTheme.typography.bodyMedium)
            Text("Los datos del negocio se toman de Ajustes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}