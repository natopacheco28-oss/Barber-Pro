package com.barberpro.app.ui.screens.appointments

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.appointmentDetailRoute
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(navController: NavController) {
    val vm: AgendaViewModel = viewModel()
    val date by vm.date.collectAsState()
    val appointments by vm.appointments.collectAsState()
    val weekDays by vm.weekDays.collectAsState()
    val monthDays by vm.monthDays.collectAsState()

    var tab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopBar(title = "Agenda") {
                IconButton(onClick = { vm.goToToday() }) { Icon(Icons.Default.Today, "Hoy") }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(com.barberpro.app.ui.navigation.Screen.NewAppointment.route) }) {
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
                1 -> WeeklyView(date, weekDays, onSelect = { vm.setDate(it); tab = 0 })
                2 -> MonthlyView(date, monthDays, onSelect = { vm.setDate(it); tab = 0 })
            }
        }
    }
}

@Composable
private fun DailyView(
    date: String,
    appointments: List<AppointmentEntity>,
    vm: AgendaViewModel,
    navController: NavController
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.setDate(DateUtils.shiftDate(date, -1)) }) { Icon(Icons.Default.ChevronLeft, "Día anterior") }
            Text(DateUtils.formatDate(date), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            IconButton(onClick = { vm.setDate(DateUtils.shiftDate(date, 1)) }) { Icon(Icons.Default.ChevronRight, "Día siguiente") }
        }
        Spacer(Modifier.height(8.dp))
        if (appointments.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Event, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Sin citas para este día", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(appointments, key = { it.id }) { a ->
                    Card(onClick = { navController.navigate(appointmentDetailRoute(a.id)) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${DateUtils.formatTime(a.startTime)} - ${DateUtils.formatTime(a.endTime)}", fontWeight = FontWeight.SemiBold)
                                Text(statusLabel(a.status), style = MaterialTheme.typography.bodySmall, color = statusColor(a.status))
                            }
                            Text(CurrencyFmt.format(a.price), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyView(
    date: String,
    days: List<AgendaViewModel.DayCount>,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Próximos 7 días", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (days.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days, key = { it.date }) { d ->
                    val isToday = d.date == DateUtils.today()
                    Card(
                        onClick = { onSelect(d.date) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (isToday) CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ) else CardDefaults.cardColors()
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    DateUtils.formatDate(d.date),
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    if (d.count == 0) "Sin citas" else "${d.count} cita(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (d.count > 0) {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                    Text("${d.count}", color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyView(
    date: String,
    days: List<AgendaViewModel.DayCount>,
    onSelect: (String) -> Unit
) {
    val prefix = date.substring(0, 7)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Mes: $prefix",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        // Encabezado de días de semana (lun-dom)
        Row(Modifier.fillMaxWidth()) {
            listOf("L", "M", "M", "J", "V", "S", "D").forEach { d ->
                Text(
                    d,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        if (days.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            // Alinea el día 1 del mes bajo su día de semana (lunes = 0).
            val firstDayOfWeek = try {
                java.time.LocalDate.parse(days.first().date).dayOfWeek.value % 7 // Mon=0..Sun=6
            } catch (e: Exception) { 0 }
            val cells: List<AgendaViewModel.DayCount?> =
                List(firstDayOfWeek) { null } + days
            val chunks = cells.chunked(7)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(chunks.size) { rowIdx ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chunks[rowIdx].forEach { d ->
                            if (d == null) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                DayCell(
                                    day = d,
                                    isToday = d.date == DateUtils.today(),
                                    isSelected = d.date == date,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelect(d.date) }
                                )
                            }
                        }
                        // Completa la última fila
                        repeat(7 - chunks[rowIdx].size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: AgendaViewModel.DayCount,
    isToday: Boolean,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val dayNum = day.date.substring(8).toIntOrNull() ?: 0
    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer
        day.count > 0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        day.count > 0 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier.aspectRatio(1f).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = bg
    ) {
        Column(
            Modifier.fillMaxSize().padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("$dayNum", style = MaterialTheme.typography.labelLarge, color = fg)
            if (day.count > 0) {
                Text(
                    "${day.count}",
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            }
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

@Composable
private fun statusColor(status: String): Color = when (status) {
    "PENDING" -> Color(0xFFC8A24A)
    "CONFIRMED" -> Color(0xFF2E7D32)
    "IN_PROGRESS" -> Color(0xFF1565C0)
    "FINISHED" -> Color(0xFF6B655C)
    "CANCELED" -> Color(0xFFB3261E)
    "NO_SHOW" -> Color(0xFF7B1FA2)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
