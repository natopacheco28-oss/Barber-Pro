package com.barberpro.app.ui.screens.clients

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
fun NewClientScreen(navController: NavController) {
    val vm: NewClientViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val name by vm.name
    val phone by vm.phone
    val prefs by vm.preferences
    val notes by vm.notes

    Scaffold(topBar = { TopBar(title = "Nuevo cliente", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { vm.name.value = it }, label = { Text("Nombre completo") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { vm.phone.value = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = prefs, onValueChange = { vm.preferences.value = it }, label = { Text("Preferencias") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { vm.notes.value = it }, label = { Text("Observaciones") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                scope.launch { if (vm.save()) navController.popBackStack() }
            }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
        }
    }
}