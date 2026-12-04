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
fun CashierScreen(navController: NavController) {
    val vm: CashierViewModel = viewModel()
    val openReg by vm.openRegister.collectAsState()
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var closing by remember { mutableStateOf("") }

    Scaffold(topBar = { TopBar(title = "Caja", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (openReg == null) {
                Text("No hay caja abierta", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Monto inicial") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { scope.launch { vm.open(amount.toDoubleOrNull() ?: 0.0); amount = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Abrir caja") }
            } else {
                val reg = openReg!!
                Text("Caja abierta", style = MaterialTheme.typography.titleMedium)
                Text("Apertura: ${CurrencyFmt.format(reg.openingAmount)}")
                OutlinedTextField(value = closing, onValueChange = { closing = it }, label = { Text("Monto de cierre") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { scope.launch { vm.close(reg, closing.toDoubleOrNull() ?: 0.0, reg.openingAmount); closing = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar caja") }
            }
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.Payments.route) }, modifier = Modifier.fillMaxWidth()) { Text("Registrar pago") }
            Button(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.SalesHistory.route) }, modifier = Modifier.fillMaxWidth()) { Text("Historial de ventas") }
        }
    }
}