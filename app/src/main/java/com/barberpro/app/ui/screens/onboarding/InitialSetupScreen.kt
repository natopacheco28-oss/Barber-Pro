package com.barberpro.app.ui.screens.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@Composable
fun InitialSetupScreen(navController: NavController) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    Scaffold(topBar = { TopBar(title = "Configuración inicial") }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del negocio") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                scope.launch {
                    val container = (navController.context.applicationContext as com.barberpro.app.BarberProApp).container
                    container.businessDao.upsert(com.barberpro.app.data.local.entities.BusinessEntity(name = name.ifBlank { "Barber Pro" }))
                    navController.navigate(Screen.Home.route) { popUpTo(0) }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Finalizar") }
        }
    }
}