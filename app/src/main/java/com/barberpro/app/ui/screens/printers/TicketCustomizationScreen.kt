package com.barberpro.app.ui.screens.printers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import kotlinx.coroutines.flow.firstOrNull

@Composable
fun TicketCustomizationScreen(navController: NavController) {
    val context = navController.context
    val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
    val businessRepo = com.barberpro.app.data.repository.BusinessRepository(container)
    var business by remember { mutableStateOf<BusinessEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        business = businessRepo.get().firstOrNull()
        if (business == null) business = BusinessEntity()
    }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); message = null } }

    val b = business ?: BusinessEntity()

    Scaffold(
        topBar = { TopBar(title = "Personalización de tickets", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Vista previa del ticket", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(b.name.ifBlank { "Barber Pro" }, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    if (b.address.isNotBlank()) Text(b.address, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    if (b.phone.isNotBlank()) Text("Tel: ${b.phone}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Divider()
                    Text("Folio: BP-0001", fontFamily = FontFamily.Monospace)
                    Text("Fecha: 2026-12-04 10:30", fontFamily = FontFamily.Monospace)
                    Text("Cliente: Juan Pérez", fontFamily = FontFamily.Monospace)
                    Text("Barbero: Carlos", fontFamily = FontFamily.Monospace)
                    Divider()
                    Text("Corte clásico ........ $150.00", fontFamily = FontFamily.Monospace)
                    Text("Barba ............... $80.00", fontFamily = FontFamily.Monospace)
                    Divider()
                    Text("Subtotal ............ $230.00", fontFamily = FontFamily.Monospace)
                    Text("IVA ${b.taxRate}% ............ $0.00", fontFamily = FontFamily.Monospace)
                    Text("TOTAL ............... $230.00", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Divider()
                    Text("Método: Efectivo", fontFamily = FontFamily.Monospace)
                    Text("¡Gracias por su visita!", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }

            Text("Los datos del negocio se toman de Ajustes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Button(
                onClick = {
                    // Simulación de ticket de prueba
                    message = "Ticket de prueba generado (ancho ${if (b.currency == "MXN") "80" else "58"} mm). Conecta una impresora en Impresoras para imprimir."
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Generar ticket de prueba") }

            OutlinedButton(
                onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.PrinterSettings.route) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Ir a impresoras Bluetooth") }
        }
    }
}