package com.barberpro.app.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils

@Composable
fun DashboardScreen(navController: NavController) {
    val vm: DashboardViewModel = viewModel()
    val business by vm.business.collectAsState()
    val businessName by vm.businessName.collectAsState()

    LaunchedEffect(business) {
        if (business == null) {
            navController.navigate(Screen.InitialSetup.route) { popUpTo(0) { inclusive = true } }
        }
    }
    val todayAppointments by vm.todayAppointments.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val finished by vm.finishedCount.collectAsState()
    val canceled by vm.canceledCount.collectAsState()
    val upcoming by vm.upcoming.collectAsState()

    Scaffold(topBar = { TopBar(title = businessName) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Panel principal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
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
                    StatCard("Clientes", "—", Modifier.weight(1f))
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
            item { SectionHeader("Próximas citas") }
            items(todayAppointments) { appt ->
                AppointmentCard(appt, navController)
            }
            if (todayAppointments.isEmpty()) {
                item { Text("Sin citas hoy", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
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
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
    CardContainer(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Cita #${appt.id}", fontWeight = FontWeight.SemiBold)
                Text("${appt.startTime} - ${appt.endTime}", style = MaterialTheme.typography.bodySmall)
                Text("Estado: ${appt.status}", style = MaterialTheme.typography.bodySmall)
            }
            Text(CurrencyFmt.format(appt.price), fontWeight = FontWeight.Bold)
        }
    }
}