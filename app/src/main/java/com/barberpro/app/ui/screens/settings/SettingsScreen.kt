package com.barberpro.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(navController: NavController) {
    val vm: SettingsViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm.message.value) {
        vm.message.value?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    Scaffold(
        topBar = { TopBar(title = "Ajustes del negocio", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Datos del taller", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = vm.name.value, onValueChange = { vm.name.value = it }, label = { Text("Nombre comercial") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.address.value, onValueChange = { vm.address.value = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.phone.value, onValueChange = { vm.phone.value = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.whatsapp.value, onValueChange = { vm.whatsapp.value = it }, label = { Text("WhatsApp") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.email.value, onValueChange = { vm.email.value = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth())

            Divider()
            Text("Operación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = vm.currency.value, onValueChange = { vm.currency.value = it }, label = { Text("Moneda") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.taxRate.value, onValueChange = { vm.taxRate.value = it }, label = { Text("IVA %") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.defaultDuration.value, onValueChange = { vm.defaultDuration.value = it }, label = { Text("Duración cita (min)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.bufferMinutes.value, onValueChange = { vm.bufferMinutes.value = it }, label = { Text("Buffer entre citas (min)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.openTime.value, onValueChange = { vm.openTime.value = it }, label = { Text("Hora apertura (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.closeTime.value, onValueChange = { vm.closeTime.value = it }, label = { Text("Hora cierre (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.workingDays.value, onValueChange = { vm.workingDays.value = it }, label = { Text("Días laborables (1=Lun..7=Dom)") }, modifier = Modifier.fillMaxWidth())

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Fidelidad activa", modifier = Modifier.weight(1f))
                Switch(checked = vm.loyaltyEnabled.value, onCheckedChange = { vm.loyaltyEnabled.value = it })
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { scope.launch { vm.save() } },
                modifier = Modifier.fillMaxWidth(),
                enabled = !vm.saving.value
            ) {
                if (vm.saving.value) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Save, null)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Guardar cambios")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}