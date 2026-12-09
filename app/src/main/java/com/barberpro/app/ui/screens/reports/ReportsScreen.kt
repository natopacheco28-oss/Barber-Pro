package com.barberpro.app.ui.screens.reports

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.BarChart
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.DonutChart
import com.barberpro.app.ui.components.HorizontalBarChart
import com.barberpro.app.ui.components.LineChart
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.StatCard
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpElectricBlue
import com.barberpro.app.ui.theme.BpGold
import com.barberpro.app.ui.theme.BpSuccess
import com.barberpro.app.ui.theme.BpTurquoise
import com.barberpro.app.ui.theme.BpWarning
import com.barberpro.app.util.CurrencyFmt

@Composable
fun ReportsScreen(navController: NavController) {
    val vm: ReportsViewModel = viewModel()
    val period by vm.period.collectAsState()
    val sales by vm.sales.collectAsState()
    val appointments by vm.appointments.collectAsState()

    // Totales fijos
    val todayTotal by vm.todayTotal.collectAsState()
    val weekTotal by vm.weekTotal.collectAsState()
    val monthTotal by vm.monthTotal.collectAsState()
    val error by vm.error.collectAsState()

    Scaffold(topBar = { TopBar(title = "Reportes", onBack = { navController.popBackStack() }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selector de período
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.values().forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { vm.setPeriod(p) },
                        label = { Text(p.label) }
                    )
                }
            }

            // Un problema de datos se muestra aquí; nunca cierra la app.
            error?.let { msg ->
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        msg,
                        Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Indicadores fijos
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Ingresos hoy", CurrencyFmt.format(todayTotal), Icons.Default.Payments, BpSuccess, Modifier.weight(1f))
                StatCard("7 días", CurrencyFmt.format(weekTotal), Icons.Default.CalendarMonth, BpElectricBlue, Modifier.weight(1f))
                StatCard("30 días", CurrencyFmt.format(monthTotal), Icons.Default.TrendingUp, BpTurquoise, Modifier.weight(1f))
            }

            // Indicadores del período
            SectionHeader("Período: ${period.label}")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Ingresos", CurrencyFmt.format(vm.income(sales)), Icons.Default.AttachMoney, BpGold, Modifier.weight(1f))
                StatCard("Ventas", sales.size.toString(), Icons.Default.Receipt, BpElectricBlue, Modifier.weight(1f))
                StatCard("Ticket prom.", CurrencyFmt.format(vm.avgTicket(sales)), Icons.Default.ShoppingCart, BpTurquoise, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Citas", appointments.size.toString(), Icons.Default.Event, BpWarning, Modifier.weight(1f))
                StatCard("Servicios", vm.servicesPerformed(appointments).toString(), Icons.Default.ContentCut, BpElectricBlue, Modifier.weight(1f))
                StatCard("Clientes", vm.clientsServed(sales, appointments).toString(), Icons.Default.People, BpSuccess, Modifier.weight(1f))
            }

            // Gráfica 1: ingresos por día (barras)
            SectionHeader("Ingresos por día")
            CardContainer(Modifier.fillMaxWidth()) {
                val byDay = vm.incomeByDay()
                if (byDay.all { it.second == 0.0 } && sales.isEmpty()) {
                    EmptyChartMessage("Sin ventas en este período")
                } else {
                    BarChart(data = byDay, modifier = Modifier.fillMaxWidth())
                }
            }

            // Gráfica 2: línea de tendencia
            SectionHeader("Tendencia de ingresos")
            CardContainer(Modifier.fillMaxWidth()) {
                val byDay = vm.incomeByDay()
                if (byDay.isEmpty() || byDay.all { it.second == 0.0 }) {
                    EmptyChartMessage("Sin datos suficientes")
                } else {
                    LineChart(data = byDay, modifier = Modifier.fillMaxWidth())
                }
            }

            // Gráfica 3: servicios más vendidos (donut)
            SectionHeader("Servicios más solicitados")
            CardContainer(Modifier.fillMaxWidth()) {
                val top = vm.topServices()
                if (top.isEmpty()) {
                    EmptyChartMessage("Aún no hay citas en este período")
                } else {
                    DonutChart(data = top, modifier = Modifier.fillMaxWidth())
                }
            }

            // Gráfica 4: rendimiento por barbero
            SectionHeader("Rendimiento por barbero")
            CardContainer(Modifier.fillMaxWidth()) {
                val perf = vm.barberPerformance()
                if (perf.isEmpty()) {
                    EmptyChartMessage("Sin citas finalizadas en este período")
                } else {
                    HorizontalBarChart(data = perf, modifier = Modifier.fillMaxWidth())
                }
            }

            // Gráfica 5: citas por estado (donut)
            SectionHeader("Citas por estado")
            CardContainer(Modifier.fillMaxWidth()) {
                val byStatus = vm.appointmentsByStatus()
                if (byStatus.isEmpty()) {
                    EmptyChartMessage("Sin citas en este período")
                } else {
                    DonutChart(data = byStatus, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EmptyChartMessage(text: String) {
    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.BarChart, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}
