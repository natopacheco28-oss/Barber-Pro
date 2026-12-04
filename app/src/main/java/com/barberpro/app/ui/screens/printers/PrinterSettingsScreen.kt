package com.barberpro.app.ui.screens.printers

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.printer.PrinterManager
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch

@Composable
fun PrinterSettingsScreen(navController: NavController) {
    val context = navController.context
    val pm = remember { PrinterManager(context) }
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Sin conexión") }
    var message by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); message = null } }

    Scaffold(
        topBar = { TopBar(title = "Impresoras", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Impresoras térmicas Bluetooth ESC/POS", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Text("Anchos soportados: 58 mm y 80 mm.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Dirección MAC (AA:BB:CC:DD:EE:FF)") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    scope.launch {
                        val ok = pm.connect(address)
                        status = if (ok) "Conectada" else "Error de conexión"
                        message = if (ok) "Impresora conectada" else "No se pudo conectar"
                    }
                }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Conectar") }
                OutlinedButton(onClick = { pm.disconnect(); status = "Desconectada"; message = "Desconectada" }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Desconectar") }
            }
            Text("Estado: $status", style = MaterialTheme.typography.bodyMedium)

            Divider()
            Text("Ticket de prueba", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Button(
                onClick = {
                    scope.launch {
                        val ok = pm.printText("BARBER PRO - TICKET DE PRUEBA")
                        pm.feed(2)
                        pm.cut()
                        message = if (ok) "Ticket de prueba enviado" else "Conecta una impresora primero"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Imprimir ticket de prueba") }

            OutlinedButton(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.TicketCustomization.route) }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Personalizar ticket") }
        }
    }
}