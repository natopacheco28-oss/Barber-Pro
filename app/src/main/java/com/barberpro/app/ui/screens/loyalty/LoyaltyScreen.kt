package com.barberpro.app.ui.screens.loyalty

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@Composable
fun LoyaltyScreen(navController: NavController) {
    val vm: LoyaltyViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val rule by vm.rule.collectAsState()
    val pointsPerVisit by vm.pointsPerVisit
    val pointsPerPeso by vm.pointsPerPeso
    val pointValue by vm.pointValue
    val minRedeem by vm.minRedeem

    Scaffold(topBar = { TopBar(title = "Fidelidad", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { navController.navigate(Screen.Rewards.route) }, modifier = Modifier.fillMaxWidth()) { Text("Catálogo de recompensas") }
            OutlinedTextField(value = pointsPerVisit, onValueChange = { vm.pointsPerVisit.value = it }, label = { Text("Puntos por visita") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pointsPerPeso, onValueChange = { vm.pointsPerPeso.value = it }, label = { Text("Puntos por peso gastado") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = pointValue, onValueChange = { vm.pointValue.value = it }, label = { Text("Valor monetario por punto") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = minRedeem, onValueChange = { vm.minRedeem.value = it }, label = { Text("Mínimo para canjear") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { scope.launch { vm.save() } }, modifier = Modifier.fillMaxWidth()) { Text("Guardar configuración") }
        }
    }
}