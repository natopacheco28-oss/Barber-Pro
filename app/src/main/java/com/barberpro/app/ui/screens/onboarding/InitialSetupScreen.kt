package com.barberpro.app.ui.screens.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.BarberProApp
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@Composable
fun InitialSetupScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val container = (context.applicationContext as BarberProApp).container
    val repo = remember { BusinessRepository(container) }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var openTime by remember { mutableStateOf("09:00") }
    var closeTime by remember { mutableStateOf("20:00") }
    var saving by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    // Si ya hay datos (p. ej. el usuario volvió atrás), precarga el formulario
    // para no perder lo que ya registró.
    LaunchedEffect(Unit) {
        repo.get().firstOrNull()?.let { b ->
            name = b.name
            phone = b.phone
            whatsapp = b.whatsapp
            address = b.address
            openTime = b.openTime
            closeTime = b.closeTime
        }
    }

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
            Text(
                "Configura los datos básicos de tu barbería para comenzar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Nombre del negocio *") },
                isError = nameError,
                supportingText = {
                    if (nameError) Text("El nombre es obligatorio")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp (con código de país, ej. +52...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = openTime,
                    onValueChange = { openTime = it },
                    label = { Text("Apertura (ej. 9:00 AM)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = closeTime,
                    onValueChange = { closeTime = it },
                    label = { Text("Cierre (ej. 8:00 PM)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                "Podrás agregar logo, IVA y más opciones desde Ajustes y Personalización de tickets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                        return@Button
                    }
                    scope.launch {
                        saving = true
                        try {
                            // Conserva campos previos (logo, IVA, etc.) si ya existía registro.
                            val existing = repo.get().firstOrNull()
                            val entity = (existing ?: BusinessEntity()).copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                whatsapp = whatsapp.trim(),
                                address = address.trim(),
                                openTime = com.barberpro.app.util.DateUtils.normalizeTime(openTime) ?: "09:00",
                                closeTime = com.barberpro.app.util.DateUtils.normalizeTime(closeTime) ?: "20:00"
                            )
                            repo.upsert(entity)
                            navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } }
                        } finally {
                            saving = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !saving
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Finalizar y entrar")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
