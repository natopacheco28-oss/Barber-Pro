package com.barberpro.app.ui.screens.quickattention

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.InitialsAvatar
import com.barberpro.app.ui.components.PrimaryButton
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.printer.TicketPrinter
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAttentionScreen(navController: NavController) {
    val vm: QuickAttentionViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val clients by vm.filteredClients.collectAsState()
    val allClients by vm.clients.collectAsState()
    val services by vm.services.collectAsState()
    val barbers by vm.barbers.collectAsState()
    val receipt by vm.receipt
    val error by vm.error
    val processing by vm.processing
    val searchQuery by vm.searchQuery.collectAsState()
    val selectedClientId by vm.selectedClientId.collectAsState()
    val walkIn by vm.walkIn.collectAsState()
    val walkInName by vm.walkInName.collectAsState()
    val cashReceived by vm.cashReceived.collectAsState()
    var servicesExpanded by remember { mutableStateOf(false) }

    // ── Estado final: comprobante ──
    receipt?.let { r ->
        Scaffold(topBar = { TopBar(title = "Comprobante") }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            }
                        }
                        Text("Venta registrada", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Folio ${r.folio}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            DateUtils.formatDateTime(r.date, r.time),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        ReceiptRow("Cliente", r.clientName)
                        ReceiptRow("Servicio", r.serviceNames)
                        if (r.barberName.isNotBlank()) ReceiptRow("Barbero", r.barberName)
                        ReceiptRow("Método", r.method)
                        if (r.method == "Efectivo" && r.cashReceived > 0) {
                            ReceiptRow("Recibido", CurrencyFmt.format(r.cashReceived))
                            ReceiptRow("Cambio", CurrencyFmt.format(r.change))
                        }
                        HorizontalDivider()
                        Text(
                            CurrencyFmt.format(r.total),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (r.pointsEarned > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    "+${r.pointsEarned} puntos de fidelidad",
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                PrimaryButton("Imprimir comprobante", onClick = {
                    scope.launch { printReceipt(appContext, r) }
                }, icon = Icons.Default.Print, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { vm.reset() },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Nueva atención") }
                TextButton(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al inicio")
                }
            }
        }
        return
    }

    // ── Flujo principal ──
    Scaffold(
        topBar = { TopBar(title = "Atención rápida", onBack = { navController.popBackStack() }) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Paso 1: cliente. Las sugerencias aparecen al escribir; nunca se
            // despliega la lista completa de clientes registrados.
            item {
                val selectedClient = allClients.firstOrNull { it.id == selectedClientId }
                SectionHeader("1 · Cliente")
                if (!walkIn) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { vm.onSearchChange(it) },
                        label = { Text("Escribe el nombre o teléfono") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        when {
                            selectedClient != null -> "Cliente registrado: ${selectedClient.fullName}"
                            searchQuery.isNotBlank() && clients.isEmpty() ->
                                "Sin coincidencias. Activa “Cliente no registrado” para cobrar así."
                            else -> "Las coincidencias aparecen mientras escribes."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedClient != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Cliente no registrado", fontWeight = FontWeight.Medium)
                        Text(
                            "Cobra sin darlo de alta",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = walkIn, onCheckedChange = { vm.setWalkIn(it) })
                }
                if (walkIn) {
                    OutlinedTextField(
                        value = walkInName,
                        onValueChange = { vm.walkInName.value = it },
                        label = { Text("Nombre (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.NewClient.route) }) {
                    Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Registrar cliente nuevo")
                }
            }
            if (!walkIn && searchQuery.isNotBlank()) {
                items(clients, key = { "c${it.id}" }) { c ->
                    Card(
                        onClick = { vm.selectClient(c) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InitialsAvatar(c.fullName)
                            Column(Modifier.weight(1f)) {
                                Text(c.fullName, fontWeight = FontWeight.SemiBold)
                                Text(c.phone.ifBlank { "Sin teléfono" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.AddCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Paso 2: servicios (se abre al tocar, para no llenar la pantalla)
            item {
                SectionHeader("2 · Servicio", "Toca para ver la lista")
                val selectedNames = services
                    .filter { it.id in vm.selectedServiceIds.value }
                    .joinToString(", ") { it.name }
                Card(onClick = { servicesExpanded = !servicesExpanded }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                selectedNames.ifBlank { "Seleccionar servicios" },
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                if (selectedNames.isBlank()) "${services.size} servicios disponibles"
                                else "${vm.selectedServiceIds.value.size} seleccionados · ${CurrencyFmt.format(vm.totalPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (servicesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (servicesExpanded) "Cerrar lista" else "Abrir lista"
                        )
                    }
                }
                if (services.isEmpty()) {
                    Text(
                        "No hay servicios activos. Créalos desde Servicios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (servicesExpanded) {
                    Card(Modifier.fillMaxWidth()) {
                        // Altura máxima con scroll: soporta muchos servicios sin
                        // empujar el resto del formulario fuera de la pantalla.
                        Column(
                            Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            services.forEachIndexed { index, s ->
                                val selected = s.id in vm.selectedServiceIds.value
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { vm.toggleService(s.id) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = selected, onCheckedChange = { vm.toggleService(s.id) })
                                    Column(Modifier.weight(1f)) {
                                        Text(s.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${s.durationMinutes.takeIf { it > 0 } ?: vm.totalDuration} min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(CurrencyFmt.format(s.price), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                if (index < services.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // Paso 3: barbero
            item {
                SectionHeader("3 · Barbero")
            }
            items(barbers, key = { "b${it.id}" }) { b ->
                val selected = vm.selectedBarberId.value == b.id
                FilterChip(
                    selected = selected,
                    onClick = { vm.selectBarber(b.id) },
                    label = { Text(b.name) },
                    leadingIcon = {
                        if (selected) Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                        else Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp))
                    }
                )
            }

            // Resumen + cobro
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("4 · Cobro")
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Duración", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${vm.totalDuration} min", fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total a cobrar", style = MaterialTheme.typography.titleMedium)
                            Text(
                                CurrencyFmt.format(vm.totalPrice),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text("Método de pago", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Efectivo", "Transferencia", "Tarjeta").forEach { m ->
                                FilterChip(
                                    selected = vm.paymentMethod.value == m,
                                    onClick = { vm.paymentMethod.value = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        if (vm.paymentMethod.value == "Efectivo") {
                            OutlinedTextField(
                                value = cashReceived,
                                onValueChange = { text ->
                                    // Solo números y un punto decimal.
                                    vm.cashReceived.value = text.filter { it.isDigit() || it == '.' }
                                },
                                label = { Text("¿Con cuánto pagó?") },
                                prefix = { Text("$") },
                                singleLine = true,
                                isError = vm.receivedIsShort,
                                supportingText = {
                                    when {
                                        vm.receivedIsShort -> Text("No alcanza para cubrir ${CurrencyFmt.format(vm.totalPrice)}")
                                        vm.receivedAmount != null -> Text("Cambio: ${CurrencyFmt.format(vm.changeAmount)}")
                                        else -> Text("Opcional: escribe el monto para calcular el cambio")
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            error?.let { msg ->
                item {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            msg,
                            Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item {
                PrimaryButton(
                    text = if (processing) "Registrando…" else "Confirmar atención y cobrar",
                    onClick = { scope.launch { vm.confirm { } } },
                    enabled = !processing,
                    icon = Icons.Default.PointOfSale,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(0.6f))
    }
}

private suspend fun printReceipt(context: android.content.Context, r: QuickAttentionViewModel.Receipt) {
    val pm = com.barberpro.app.printer.PrinterManager(context)
    val target = pm.lastPrinter()
    if (target == null || !pm.connect(target.address, target)) return
    val ticket = TicketPrinter.load(context)
    TicketPrinter.printHeader(pm, ticket)
    TicketPrinter.printReceiptInfo(pm, "COMPROBANTE", r.folio, r.date, r.time)
    pm.printText("Cliente: ${r.clientName}")
    pm.printText("Servicio: ${r.serviceNames}")
    if (r.barberName.isNotBlank()) pm.printText("Barbero: ${r.barberName}")
    pm.printText("Metodo: ${r.method}")
    pm.printText("--------------------------------")
    pm.bold(true)
    pm.printText("TOTAL: ${CurrencyFmt.format(r.total)}")
    if (r.method == "Efectivo" && r.cashReceived > 0) {
        pm.printText("Recibido: ${CurrencyFmt.format(r.cashReceived)}")
        pm.printText("Cambio: ${CurrencyFmt.format(r.change)}")
    }
    pm.bold(false)
    if (r.pointsEarned > 0) pm.printText("Puntos: +${r.pointsEarned}")
    TicketPrinter.printFooter(pm, ticket)
    pm.feed(2)
    pm.cut()
    pm.disconnect()
}
