package com.barberpro.app.ui.screens.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@Composable
fun InitialSetupScreen(navController: NavController) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var openTime by remember { mutableStateOf("09:00") }
    var closeTime by remember { mutableStateOf("20:00") }
    var saving by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopBar(title = "Configuración inicial del taller") }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bienvenido a BARBER PRO", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Configura los datos básicos de tu barbería para comenzar.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del negocio *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = openTime, onValueChange = { openTime = it }, label = { Text("Hora apertura (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = closeTime, onValueChange = { closeTime = it }, label = { Text("Hora cierre (HH:mm)") }, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        val container = (navController.context.applicationContext as com.barberpro.app.BarberProApp).container
                        container.businessDao.upsert(
                            BusinessEntity(
                                name = name.ifBlank { "Barber Pro" },
                                phone = phone,
                                whatsapp = whatsapp,
                                address = address,
                                openTime = openTime.ifBlank { "09:00" },
                                closeTime = closeTime.ifBlank { "20:00" }
                            )
                        )
                        saving = false
                        navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Finalizar y entrar")
            }
        }
    }
}