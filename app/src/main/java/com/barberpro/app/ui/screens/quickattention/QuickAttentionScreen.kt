package com.barberpro.app.ui.screens.quickattention

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar

@Composable
fun QuickAttentionScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Atención rápida", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.Agenda.route) }, modifier = Modifier.fillMaxWidth()) { Text("Ver siguiente cita") }
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.Payments.route) }, modifier = Modifier.fillMaxWidth()) { Text("Cobrar") }
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.NewClient.route) }, modifier = Modifier.fillMaxWidth()) { Text("Registrar cliente") }
        }
    }
}