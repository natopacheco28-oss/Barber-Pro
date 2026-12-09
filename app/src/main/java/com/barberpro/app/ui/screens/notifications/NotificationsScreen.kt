package com.barberpro.app.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.data.local.entities.NotificationEntity
import com.barberpro.app.data.local.entities.WhatsAppLogEntity
import com.barberpro.app.ui.components.EmptyState
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.NotificationPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WhatsAppGreen = Color(0xFF25D366)

private data class Category(val id: String, val label: String)

@Composable
fun NotificationsScreen(navController: NavController) {
    val vm: NotificationsViewModel = viewModel()
    val filter by vm.filter.collectAsState()
    val filtered by vm.filtered.collectAsState()
    val waLogs by vm.waLogs.collectAsState()
    val unread by vm.unreadCount.collectAsState()
    val settings by vm.reminderSettings
    var showSettings by remember { mutableStateOf(false) }

    val categories = listOf(
        Category("ALL", "Todas"),
        Category("APPOINTMENT", "Citas"),
        Category("REMINDER", "Recordatorios"),
        Category("WHATSAPP", "WhatsApp"),
        Category("SYSTEM", "Sistema")
    )

    Scaffold(
        topBar = {
            TopBar(
                title = if (unread > 0) "Notificaciones ($unread)" else "Notificaciones",
                onBack = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = { showSettings = !showSettings }) {
                        Icon(Icons.Default.Tune, "Configurar recordatorios")
                    }
                    IconButton(onClick = { vm.markAllRead() }) {
                        Icon(Icons.Default.DoneAll, "Marcar todo leído")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Filtros de categoría
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { c ->
                    FilterChip(
                        selected = filter == c.id,
                        onClick = { vm.setFilter(c.id) },
                        label = { Text(c.label) }
                    )
                }
            }

            // Configuración de recordatorios (expandible)
            if (showSettings) {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Recordatorios de citas", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Switch(checked = settings.enabled, onCheckedChange = { vm.setEnabled(it) })
                        }
                        Text(
                            "Avisar antes de cada cita (predeterminado: 20 minutos).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NotificationPrefs.PRESET_MINUTES.forEach { m ->
                                FilterChip(
                                    selected = settings.minutesBefore == m,
                                    onClick = { vm.setMinutes(m) },
                                    label = { Text("$m min") },
                                    enabled = settings.enabled
                                )
            }
                        }
                        // Personalizado
                        var custom by remember { mutableStateOf("") }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = custom,
                                onValueChange = { custom = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Personalizado (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = settings.enabled
                            )
                            OutlinedButton(
                                onClick = {
                                    custom.toIntOrNull()?.let { if (it in 1..1440) vm.setMinutes(it) }
                                },
                                enabled = settings.enabled && (custom.toIntOrNull() ?: 0) in 1..1440
                            ) { Text("Aplicar") }
                        }
                    }
                }
            }

            when {
                filtered.isEmpty() && waLogs.isEmpty() -> {
                    EmptyState(
                        "Sin notificaciones",
                        icon = Icons.Default.NotificationsNone,
                        modifier = Modifier.padding(top = 48.dp)
                    )
                }
                else -> {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Notificaciones del sistema/citas/recordatorios
                        if (filter == "ALL" || filter != "WHATSAPP") {
                            items(filtered, key = { "n${it.id}" }) { n ->
                                NotificationCard(n, onRead = { vm.markRead(n) })
                            }
                        }
                        // Logs de WhatsApp (solo en ALL o WHATSAPP)
                        if (filter == "ALL" || filter == "WHATSAPP") {
                            if (waLogs.isNotEmpty()) {
                                item { SectionHeader("Actividad de WhatsApp") }
                                items(waLogs, key = { "w${it.id}" }) { log ->
                                    WaLogCard(log, onMarkSent = { vm.markWaSent(log) })
                                }
                            }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(n: NotificationEntity, onRead: () -> Unit) {
    val (icon, color) = iconFor(n.type)
    Card(
        onClick = onRead,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (n.read) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (n.read) 1.dp else 3.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.15f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(n.title, fontWeight = if (n.read) FontWeight.Medium else FontWeight.Bold, maxLines = 2)
                if (n.body.isNotBlank()) {
                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                Text(formatTs(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!n.read) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun WaLogCard(log: WhatsAppLogEntity, onMarkSent: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = WhatsAppGreen.copy(alpha = 0.15f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Chat, null, tint = WhatsAppGreen, modifier = Modifier.size(20.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (log.type == "REMINDER") "Recordatorio WhatsApp" else "Confirmación WhatsApp",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Cliente #${log.clientId} · Cita #${log.appointmentId ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(formatTs(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (log.status == "SENT") {
                Surface(shape = MaterialTheme.shapes.small, color = Color(0xFF20A675).copy(alpha = 0.15f)) {
                    Text(
                        "Enviado",
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF20A675),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                TextButton(onClick = onMarkSent) { Text("Marcar enviado", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

private fun iconFor(type: String): Pair<ImageVector, Color> = when (type) {
    "REMINDER" -> Icons.Default.Alarm to Color(0xFFF0A33B)
    "APPOINTMENT" -> Icons.Default.Event to Color(0xFF4778E8)
    "WHATSAPP" -> Icons.Default.Chat to Color(0xFF25D366)
    "SYSTEM" -> Icons.Default.Info to Color(0xFF24B8A6)
    else -> Icons.Default.Notifications to Color(0xFF788195)
}

private fun formatTs(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale("es", "MX")).format(Date(ts))
