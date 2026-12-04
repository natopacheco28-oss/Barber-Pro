package com.barberpro.app.ui.screens.cashier

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import kotlinx.coroutines.launch

@Composable
fun PaymentsScreen(navController: NavController) {
    val vm: PaymentsViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val total by vm.total
    val method by vm.method
    val concept by vm.concept

    Scaffold(topBar = { TopBar(title = "Registrar pago", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = concept, onValueChange = { vm.concept.value = it }, label = { Text("Concepto") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = total, onValueChange = { vm.total.value = it }, label = { Text("Total") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = method, onValueChange = { vm.method.value = it }, label = { Text("Método (Efectivo/Transferencia/Tarjeta)") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { scope.launch { vm.save(); navController.popBackStack() } }, modifier = Modifier.fillMaxWidth()) { Text("Guardar pago") }
        }
    }
}