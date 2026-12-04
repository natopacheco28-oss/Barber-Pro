package com.barberpro.app.ui.screens.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils

@Composable
fun DashboardScreen(navController: NavController) {
    val vm: DashboardViewModel = viewModel()
    val businessState by vm.businessState.collectAsState()
    val businessName by vm.businessName.collectAsState()
    val todayAppointments by vm.todayAppointments.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val finished by vm.finishedCount.collectAsState()
    val canceled by vm.canceledCount.collectAsState()
    val upcoming by vm.upcoming.collectAsState()
    val clientsCount by vm.clientsCount.collectAsState()

    // Solo redirige al setup cuando el flujo YA emitió y no hay negocio.
    // Evita el parpadeo/carrera que reenviaba al setup con datos ya guardados.
    LaunchedEffect(businessState.loaded, businessState.business) {
        if (businessState.loaded && businessState.business == null) {
            navController.navigate(Screen.InitialSetup.route) { popUpTo(0) { inclusive = true } }
        }
    }

    Scaffold(topBar = { TopBar(title = businessName) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Panel principal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            item {
                Text(
                    DateUtils.formatDate(vm.today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Citas hoy", todayAppointments.size.toString(), Modifier.weight(1f))
                    StatCard("Pendientes", pending.toString(), Modifier.weight(1f))
                    StatCard("Finalizadas", finished.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Canceladas", canceled.toString(), Modifier.weight(1f))
                    StatCard("Próximas", upcoming.size.toString(), Modifier.weight(1f))
                    StatCard("Clientes", clientsCount.toString(), Modifier.weight(1f))
                }
            }
            item { SectionHeader("Accesos rápidos") }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("Nueva cita", Icons.Default.Add, Modifier.weight(1f)) { navController.navigate(Screen.NewAppointment.route) }
                    QuickAction("Cliente", Icons.Default.PersonAdd, Modifier.weight(1f)) { navController.navigate(Screen.NewClient.route) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("Cobrar", Icons.Default.Payments, Modifier.weight(1f)) { navController.navigate(Screen.Payments.route) }
                    QuickAction("Agenda", Icons.Default.CalendarMonth, Modifier.weight(1f)) { navController.navigate(Screen.Agenda.route) }
                }
            }
            item { SectionHeader("Citas de hoy") }
            items(todayAppointments, key = { it.id }) { appt ->
                AppointmentCard(appt, navController)
            }
            if (todayAppointments.isEmpty()) {
                item {
                    CardContainer(Modifier.fillMaxWidth()) {
                        Text("Sin citas hoy", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Crea una desde Nueva cita o la Agenda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    CardContainer(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.height(56.dp), shape = MaterialTheme.shapes.large) {
        Icon(icon, null)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun AppointmentCard(appt: AppointmentEntity, navController: NavController) {
    CardContainer(
        Modifier
            .fillMaxWidth()
            .clickable { navController.navigate(com.barberpro.app.ui.navigation.appointmentDetailRoute(appt.id)) }
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Cita #${appt.id}", fontWeight = FontWeight.SemiBold)
                Text("${appt.startTime} - ${appt.endTime}", style = MaterialTheme.typography.bodySmall)
                Text("Estado: ${statusLabel(appt.status)}", style = MaterialTheme.typography.bodySmall)
            }
            Text(CurrencyFmt.format(appt.price), fontWeight = FontWeight.Bold)
        }
    }
}

private fun statusLabel(status: String): String = when (status) {
    "PENDING" -> "Pendiente"
    "CONFIRMED" -> "Confirmada"
    "IN_PROGRESS" -> "En curso"
    "FINISHED" -> "Finalizada"
    "CANCELED" -> "Cancelada"
    "NO_SHOW" -> "No asistió"
    else -> status
}
