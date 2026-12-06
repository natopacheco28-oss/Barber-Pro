package com.barberpro.app.ui.screens.commissions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.BarChart
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpSuccess
import com.barberpro.app.util.CurrencyFmt

@Composable
fun CommissionsScreen(navController: NavController) {
    val vm: CommissionsViewModel = viewModel()
    val period by vm.period.collectAsState()
    val selectedBarber by vm.barberId.collectAsState()
    val mode by vm.mode.collectAsState()
    val barbers by vm.barbers.collectAsState()
    val sales by vm.sales.collectAsState()
    val todaySales by vm.todaySales.collectAsState()

    // Recompute on every relevant state change
    val summary = remember(sales, barbers, selectedBarber, mode) { vm.summary() }
    val history = remember(sales, barbers, selectedBarber) { vm.history() }
    val closing = remember(todaySales, barbers) { vm.todayClose() }
    val chartData = remember(summary) { vm.rankingChart() }

    Scaffold(
        topBar = { TopBar(title = "Comisiones y productividad", onBack = { navController.popBackStack() }) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Filtros ─────────────────────────────────────
            SectionHeader("Periodo y empleado")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommissionPeriod.entries.forEach { p ->
                    FilterChip(selected = period == p, onClick = { vm.setPeriod(p) }, label = { Text(p.label) })
                }
            }
            // Filtro por empleado (scroll horizontal si hay muchos)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedBarber == null, onClick = { vm.setBarber(null) }, label = { Text("Todos") })
                barbers.forEach { b ->
                    FilterChip(
                        selected = selectedBarber == b.id,
                        onClick = { vm.setBarber(if (selectedBarber == b.id) null else b.id) },
                        label = { Text(b.name) }
                    )
                }
            }

            // ── Cierre diario ───────────────────────────────
            SectionHeader("Cierre de hoy")
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ClosingStat("Cortes", closing.cuts.toString(), Modifier.weight(1f))
                        ClosingStat("Ingresos", CurrencyFmt.format(closing.revenue), Modifier.weight(1f))
                        ClosingStat("Comisiones", CurrencyFmt.format(closing.commission), Modifier.weight(1f))
                    }
                    if (closing.perBarber.isNotEmpty()) {
                        HorizontalDivider()
                        closing.perBarber.forEach { s ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${s.cuts} cortes · ${CurrencyFmt.format(s.revenue)} · com. ${CurrencyFmt.format(s.commission)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Text("Aún no hay ventas hoy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ── Ranking ─────────────────────────────────────
            SectionHeader("Ranking del periodo")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RankingMode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { vm.setMode(m) }, label = { Text(m.label) })
                }
            }
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(14.dp)) {
                    if (chartData.isEmpty()) {
                        Text("Sin ventas en el periodo seleccionado", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        BarChart(chartData, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        summary.forEachIndexed { i, s ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${i + 1}. ${s.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${s.cuts} cortes · ${CurrencyFmt.format(s.revenue)} · com. ${CurrencyFmt.format(s.commission)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // ── Resumen por barbero ─────────────────────────
            SectionHeader("Resumen por barbero")
            if (summary.isEmpty()) {
                Text("Sin movimientos en el periodo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                summary.forEach { s ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.People, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontWeight = FontWeight.SemiBold)
                                Text("${s.cuts} cortes · ${CurrencyFmt.format(s.revenue)} en ventas",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(CurrencyFmt.format(s.commission), fontWeight = FontWeight.Bold, color = BpSuccess)
                                Text("comisión", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // ── Historial individual ────────────────────────
            SectionHeader("Historial de cortes (${history.size})")
            if (history.isEmpty()) {
                Text("Aún no hay cortes registrados en este periodo.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                history.forEach { row ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.clientName, fontWeight = FontWeight.SemiBold)
                                Text(CurrencyFmt.format(row.total), fontWeight = FontWeight.Bold)
                            }
                            Text(row.items, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.dateTime} · ${row.barberName}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("com. ${CurrencyFmt.format(row.commission)}", style = MaterialTheme.typography.bodySmall, color = BpSuccess)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ClosingStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
