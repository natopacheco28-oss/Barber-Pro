package com.barberpro.app.ui.screens.more

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen

@Composable
fun MoreScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Más") }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MoreItem("Caja", Icons.Default.PointOfSale) { navController.navigate(Screen.Cashier.route) }
            MoreItem("Fidelidad", Icons.Default.Star) { navController.navigate(Screen.Loyalty.route) }
            MoreItem("Barberos", Icons.Default.ContentCut) { navController.navigate(Screen.BarberManage.route) }
            MoreItem("Reportes", Icons.Default.BarChart) { navController.navigate(Screen.Reports.route) }
            MoreItem("Notificaciones", Icons.Default.Notifications) { navController.navigate(Screen.Notifications.route) }
            MoreItem("WhatsApp", Icons.Default.Chat) { navController.navigate(Screen.WhatsAppSettings.route) }
            MoreItem("Impresoras", Icons.Default.Print) { navController.navigate(Screen.PrinterSettings.route) }
            MoreItem("Tickets", Icons.Default.Receipt) { navController.navigate(Screen.TicketCustomization.route) }
            MoreItem("Ajustes", Icons.Default.Settings) { navController.navigate(Screen.Settings.route) }
            MoreItem("Respaldo", Icons.Default.Backup) { navController.navigate(Screen.Backup.route) }
            MoreItem("Atención rápida", Icons.Default.Bolt) { navController.navigate(Screen.QuickAttention.route) }
        }
    }
}

@Composable
private fun MoreItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}