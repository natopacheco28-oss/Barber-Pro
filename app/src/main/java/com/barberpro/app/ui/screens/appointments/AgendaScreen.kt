package com.barberpro.app.ui.screens.appointments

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
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen
import com.barberpro.app.ui.navigation.appointmentDetailRoute
import com.barberpro.app.util.DateUtils

@Composable
fun AgendaScreen(navController: NavController) {
    val vm: AgendaViewModel = viewModel()
    val date by vm.date.collectAsState()
    val appointments by vm.appointments.collectAsState()

    var tab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = { TopBar(title = "Agenda") },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(Screen.NewAppointment.route) }) {
                Icon(Icons.Default.Add, "Nueva cita")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Día") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Semana") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Mes") })
            }
            when (tab) {
                0 -> DailyView(date, appointments, vm, navController)
                1 -> WeeklyView(date, navController)
                2 -> MonthlyView(date, vm, navController)
            }
        }
    }
}

@Composable
private fun DailyView(date: String, appointments: List<AppointmentEntity>, vm: AgendaViewModel, navController: NavController) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = { vm.setDate(shiftDate(date, -1)) }) { Icon(Icons.Default.ChevronLeft, null) }
            Text(DateUtils.formatDate(date), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            IconButton(onClick = { vm.setDate(shiftDate(date, 1)) }) { Icon(Icons.Default.ChevronRight, null) }
        }
        Spacer(Modifier.height(8.dp))
        if (appointments.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { Text("Sin citas") }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(appointments) { a ->
                    Card(onClick = { navController.navigate(appointmentDetailRoute(a.id)) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("${a.startTime} - ${a.endTime}", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text("Estado: ${a.status}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(com.barberpro.app.util.CurrencyFmt.format(a.price), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyView(date: String, navController: NavController) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Vista semanal (próximos 7 días)", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        for (i in 0..6) {
            val d = shiftDate(date, i)
            Text(d, modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}

@Composable
private fun MonthlyView(date: String, vm: AgendaViewModel, navController: NavController) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Vista mensual", style = MaterialTheme.typography.titleMedium)
        Text("Mes actual: ${date.substring(0, 7)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun shiftDate(date: String, days: Int): String = com.barberpro.app.util.DateUtils.shiftDate(date, days)