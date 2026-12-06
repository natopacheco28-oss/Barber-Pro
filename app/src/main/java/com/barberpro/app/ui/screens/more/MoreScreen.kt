package com.barberpro.app.ui.screens.more

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen

data class MoreOption(val label: String, val desc: String, val icon: ImageVector, val route: String)

@Composable
fun MoreScreen(navController: NavController) {
    val options = listOf(
        MoreOption("Caja", "Apertura, cierre y movimientos", Icons.Default.PointOfSale, Screen.Cashier.route),
        MoreOption("Fidelidad", "Reglas y puntos", Icons.Default.Star, Screen.Loyalty.route),
        MoreOption("Barberos", "Equipo y horarios", Icons.Default.ContentCut, Screen.BarberManage.route),
        MoreOption("Reportes", "Ventas y métricas", Icons.Default.BarChart, Screen.Reports.route),
        MoreOption("Comisiones", "Cortes, ranking y cierre diario", Icons.Default.Payments, Screen.Commissions.route),
        MoreOption("Notificaciones", "Recordatorios", Icons.Default.Notifications, Screen.Notifications.route),
        MoreOption("WhatsApp", "Plantillas y logs", Icons.Default.Chat, Screen.WhatsAppSettings.route),
        MoreOption("Impresoras", "Bluetooth ESC/POS", Icons.Default.Print, Screen.PrinterSettings.route),
        MoreOption("Tickets", "Personalización", Icons.Default.Receipt, Screen.TicketCustomization.route),
        MoreOption("Ajustes", "Datos del negocio", Icons.Default.Settings, Screen.Settings.route),
        MoreOption("Respaldo", "Exportar / importar", Icons.Default.Backup, Screen.Backup.route),
        MoreOption("Atención rápida", "Cobro express", Icons.Default.Bolt, Screen.QuickAttention.route)
    )

    Scaffold(topBar = { TopBar(title = "Más opciones") }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(options) { opt ->
                Card(onClick = { navController.navigate(opt.route) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(opt.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(opt.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(opt.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}