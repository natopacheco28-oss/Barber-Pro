package com.barberpro.app.ui.screens.clients

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.WhatsAppHelper
import com.barberpro.app.util.CurrencyFmt

@Composable
fun ClientDetailScreen(navController: NavController, clientId: Long) {
    val vm: ClientDetailViewModel = viewModel(factory = ClientDetailViewModelFactory(clientId, navController.context as android.content.Context))
    // simpler: use default factory by passing id via savedStateHandle? We'll use a manual approach.
    val client by vm.client.collectAsState()
    val context = navController.context

    Scaffold(topBar = { TopBar(title = client?.fullName ?: "Cliente", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (client == null) {
                Text("Cargando...")
            } else {
                val c = client!!
                CardContainer(Modifier.fillMaxWidth()) {
                    Text(c.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Tel: ${c.phone}")
                    Text("Visitas: ${c.visits}")
                    Text("Puntos: ${c.points}")
                    Text("Total gastado: ${CurrencyFmt.format(c.totalSpent)}")
                    if (c.preferences.isNotBlank()) Text("Preferencias: ${c.preferences}")
                    if (c.notes.isNotBlank()) Text("Notas: ${c.notes}")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        WhatsAppHelper.openWhatsApp(context, c.phone, "¡Hola, ${c.fullName}! 💈")
                    }, modifier = Modifier.weight(1f)) { Text("WhatsApp") }
                }
            }
        }
    }
}