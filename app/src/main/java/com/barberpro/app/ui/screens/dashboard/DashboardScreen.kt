package com.barberpro.app.ui.screens.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.R
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.StatusChip
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.ui.navigation.appointmentDetailRoute
import com.barberpro.app.ui.theme.BpDeepBlue
import com.barberpro.app.ui.theme.BpElectricBlue
import com.barberpro.app.ui.theme.BpGold
import com.barberpro.app.ui.theme.BpSuccess
import com.barberpro.app.ui.theme.BpTurquoise
import com.barberpro.app.ui.theme.BpWarning
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils

@Composable
fun DashboardScreen(navController: NavController) {
    val vm: DashboardViewModel = viewModel()
    val businessState by vm.businessState.collectAsState()
    val businessName by vm.businessName.collectAsState()
    val todayAppointments by vm.todayAppointments.collectAsState()
    val upcoming by vm.upcoming.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val confirmed by vm.confirmedCount.collectAsState()
    val finished by vm.finishedCount.collectAsState()
    val canceled by vm.canceledCount.collectAsState()
    val clientsCount by vm.clientsCount.collectAsState()
    val income by vm.todayIncome.collectAsState()
    val clientsMap by vm.clientsMap.collectAsState()
    val barbersMap by vm.barbersMap.collectAsState()

    // Solo redirige al setup cuando el flujo YA emitió y no hay negocio.
    LaunchedEffect(businessState.loaded, businessState.business) {
        if (businessState.loaded && businessState.business == null) {
            navController.navigate(Screen.InitialSetup.route) { popUpTo(0) { inclusive = true } }
        }
    }

    Scaffold(
        topBar = {
            TopBar(title = businessName) {
                IconButton(onClick = { navController.navigate(Screen.Notifications.route) }) {
                    Icon(Icons.Default.Notifications, "Notificaciones")
                }
                IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                    Icon(Icons.Default.Settings, "Ajustes")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Encabezado con saludo y fecha ──
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(R.drawable.ic_bp_logo),
                        contentDescription = "BARBER PRO",
                        modifier = Modifier.size(52.dp).clip(CircleShape)
                    )
                    Column {
                        Text(vm.greeting(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            DateUtils.formatDate(vm.today),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── Tarjeta principal: ingresos del día ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(BpDeepBlue, BpElectricBlue)))
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Payments, null, tint = BpGold, modifier = Modifier.size(20.dp))
                                Text("Ingresos de hoy", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                CurrencyFmt.format(income),
                                color = Color.White,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // ── Indicadores ──
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Citas hoy", todayAppointments.size.toString(), Icons.Default.Event, BpElectricBlue, Modifier.weight(1f))
                    StatTile("Pendientes", pending.toString(), Icons.Default.HourglassTop, BpWarning, Modifier.weight(1f))
                    StatTile("Confirmadas", confirmed.toString(), Icons.Default.CheckCircle, BpSuccess, Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Finalizadas", finished.toString(), Icons.Default.TaskAlt, BpTurquoise, Modifier.weight(1f))
                    StatTile("Canceladas", canceled.toString(), Icons.Default.Cancel, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                    StatTile("Clientes", clientsCount.toString(), Icons.Default.People, BpGold, Modifier.weight(1f))
                }
            }

            // ── Accesos rápidos (Grid adaptativo: no desaparece en horizontal) ──
            item { SectionHeader("Accesos rápidos") }
            item {
                QuickActionsGrid(navController)
            }

            // ── Próximas citas ──
            item {
                SectionHeader(
                    "Próximas citas",
                    trailing = {
                        TextButton(onClick = { navController.navigate(Screen.Agenda.route) }) { Text("Ver agenda") }
                    }
                )
            }
            if (upcoming.isEmpty()) {
                item {
                    CardContainer(Modifier.fillMaxWidth()) {
                        Text("Sin citas próximas", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Crea una desde Nueva cita o la Agenda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(upcoming.take(8), key = { it.id }) { appt ->
                    UpcomingAppointmentCard(
                        appt = appt,
                        clientName = clientsMap[appt.clientId]?.fullName ?: "Cliente",
                        serviceNames = vm.serviceNamesOf(appt),
                        barberName = barbersMap[appt.barberId]?.name ?: "",
                        onClick = { navController.navigate(appointmentDetailRoute(appt.id)) }
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp)) }
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * Cuadrícula de accesos rápidos con celdas que se reflowan según el ancho:
 * en vertical 2 columnas, en horizontal/tablet 3-4. Nunca se corta el acceso
 * a Atención rápida.
 */
@Composable
private fun QuickActionsGrid(navController: NavController) {
    val actions = listOf(
        QuickActionData("Nueva cita", Icons.Default.Add, BpElectricBlue) { navController.navigate(Screen.NewAppointment.route) },
        QuickActionData("Atención rápida", Icons.Default.Bolt, BpGold) { navController.navigate(Screen.QuickAttention.route) },
        QuickActionData("Cliente", Icons.Default.PersonAdd, BpTurquoise) { navController.navigate(Screen.NewClient.route) },
        QuickActionData("Cobrar", Icons.Default.PointOfSale, BpSuccess) { navController.navigate(Screen.Payments.route) },
        QuickActionData("Agenda", Icons.Default.CalendarMonth, BpDeepBlue) { navController.navigate(Screen.Agenda.route) },
        QuickActionData("Reportes", Icons.Default.BarChart, BpWarning) { navController.navigate(Screen.Reports.route) }
    )
    // BoxWithConstraints: cantidad de columnas según ancho disponible.
    BoxWithConstraints {
        val columns = when {
            maxWidth < 360.dp -> 2
            maxWidth < 600.dp -> 3
            else -> 4
        }
        val rows = actions.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { action ->
                        QuickActionCard(action, Modifier.weight(1f))
                    }
                    // Relleno si la última fila está incompleta
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private data class QuickActionData(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionCard(action: QuickActionData, modifier: Modifier = Modifier) {
    Card(
        onClick = action.onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(shape = CircleShape, color = action.accent.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(action.icon, null, tint = action.accent, modifier = Modifier.size(22.dp)) }
            }
            Text(action.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun UpcomingAppointmentCard(
    appt: AppointmentEntity,
    clientName: String,
    serviceNames: String,
    barberName: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        DateUtils.formatTime(appt.startTime),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(clientName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(
                    listOf(serviceNames, barberName).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (appt.date != DateUtils.today()) {
                    Text(
                        DateUtils.formatDate(appt.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(CurrencyFmt.format(appt.price), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                StatusChip(appt.status)
            }
        }
    }
}
