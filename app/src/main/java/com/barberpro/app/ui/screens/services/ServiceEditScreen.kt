package com.barberpro.app.ui.screens.services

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
fun ServiceEditScreen(navController: NavController, serviceId: Long) {
    val vm: ServiceEditViewModel = viewModel(factory = ServiceEditViewModelFactory(serviceId, navController.context as android.content.Context))
    val scope = rememberCoroutineScope()
    val name by vm.name
    val price by vm.price
    val duration by vm.duration
    val category by vm.category
    val description by vm.description

    Scaffold(topBar = { TopBar(title = "Editar servicio", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { vm.name.value = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { vm.description.value = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = price, onValueChange = { vm.price.value = it }, label = { Text("Precio") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = duration, onValueChange = { vm.duration.value = it }, label = { Text("Duración (min)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { vm.category.value = it }, label = { Text("Categoría") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { scope.launch { if (vm.save()) navController.popBackStack() } }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
            OutlinedButton(onClick = { scope.launch { vm.delete(); navController.popBackStack() } }, modifier = Modifier.fillMaxWidth()) { Text("Eliminar") }
        }
    }
}