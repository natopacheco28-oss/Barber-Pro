package com.barberpro.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(navController: NavController) {
    val vm: SettingsViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val name by vm.name
    val address by vm.address
    val phone by vm.phone
    val whatsapp by vm.whatsapp
    val email by vm.email

    Scaffold(topBar = { TopBar(title = "Ajustes", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { vm.name.value = it }, label = { Text("Nombre comercial") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { vm.address.value = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { vm.phone.value = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = whatsapp, onValueChange = { vm.whatsapp.value = it }, label = { Text("WhatsApp") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { vm.email.value = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { scope.launch { vm.save() } }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
        }
    }
}