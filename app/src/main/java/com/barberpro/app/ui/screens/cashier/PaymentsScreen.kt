package com.barberpro.app.ui.screens.cashier

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpSuccess
import com.barberpro.app.util.CurrencyFmt
import kotlinx.coroutines.launch

@Composable
fun PaymentsScreen(navController: NavController) {
    val vm: PaymentsViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val total by vm.total
    val method by vm.method
    val concept by vm.concept
    val barbers by vm.barbers.collectAsState()
    var received by remember { mutableStateOf("") }

    val totalNum = total.toDoubleOrNull() ?: 0.0
    val receivedNum = received.toDoubleOrNull() ?: 0.0
    val change = receivedNum - totalNum

    Scaffold(
        topBar = { TopBar(title = "Registrar pago", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader("Datos del pago")

            OutlinedTextField(
                value = concept,
                onValueChange = { vm.concept.value = it },
                label = { Text("Concepto") },
                leadingIcon = { Icon(Icons.Default.Receipt, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Barbero que atendió (obligatorio)
            Text("Barbero que atendió *", style = MaterialTheme.typography.labelLarge)
            if (barbers.isEmpty()) {
                Text(
                    "No hay barberos activos. Registra uno en Barberos → Más.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())
                ) {
                    barbers.forEach { b ->
                        FilterChip(
                            selected = vm.selectedBarberId.value == b.id,
                            onClick = { vm.selectedBarberId.value = b.id },
                            label = { Text(b.name) },
                            leadingIcon = { Icon(Icons.Default.ContentCut, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            // Total destacado
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Payments, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text("Total a cobrar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            CurrencyFmt.format(totalNum),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = total,
                onValueChange = { vm.total.value = it },
                label = { Text("Monto") },
                leadingIcon = { Icon(Icons.Default.AttachMoney, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Método de pago con chips
            Text("Método de pago", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Efectivo", "Transferencia", "Tarjeta").forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { vm.method.value = m },
                        label = { Text(m) }
                    )
                }
            }

            // Importe recibido y cambio (efectivo)
            if (method == "Efectivo") {
                OutlinedTextField(
                    value = received,
                    onValueChange = { received = it },
                    label = { Text("Importe recibido") },
                    leadingIcon = { Icon(Icons.Default.Money, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (received.isNotBlank() && receivedNum >= 0) {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (change >= 0) BpSuccess.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Cambio", fontWeight = FontWeight.SemiBold)
                            Text(
                                CurrencyFmt.format(change.coerceAtLeast(0.0)),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (change >= 0) BpSuccess else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (vm.error.value != null) {
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        vm.error.value!!,
                        Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        if (vm.save()) {
                            snackbar.showSnackbar("Pago registrado")
                            navController.popBackStack()
                        }
                    }
                },
                enabled = totalNum > 0 && concept.isNotBlank() && vm.selectedBarberId.value != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) { Icon(Icons.Default.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Guardar pago") }

            Spacer(Modifier.height(24.dp))
        }
    }
}
