package com.barberpro.app.ui.screens.barbers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.ui.components.TopBar

@Composable
fun BarbersScreen(navController: NavController) {
    val vm: BarbersViewModel = viewModel()
    val barbers by vm.barbers.collectAsState()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { TopBar(title = "Barberos", onBack = { navController.popBackStack() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Tel") }, modifier = Modifier.weight(1f))
            }
            Button(onClick = { scope.launch { vm.add(name, phone); name = ""; phone = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Agregar barbero") }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(barbers) { b ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.name, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text(b.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { scope.launch { vm.delete(b) } }) { Icon(Icons.Default.Delete, null) }
                        }
                    }
                }
            }
        }
    }
}