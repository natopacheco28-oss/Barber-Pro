package com.barberpro.app.ui.screens.whatsapp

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.WhatsAppTemplates
import kotlinx.coroutines.launch

private val WhatsAppGreen = Color(0xFF25D366)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppSettingsScreen(navController: NavController) {
    val vm: WhatsAppSettingsViewModel = viewModel()
    val templates by vm.templates.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var confirmText by remember(templates?.confirmation) { mutableStateOf(templates?.confirmation ?: WhatsAppTemplates.DEFAULT_CONFIRMATION) }
    var reminderText by remember(templates?.reminder) { mutableStateOf(templates?.reminder ?: WhatsAppTemplates.DEFAULT_REMINDER) }
    var editing by remember { mutableStateOf<String?>(null) } // "confirmation" | "reminder" | null

    LaunchedEffect(Unit) { vm.attach(context) }

    // Inserción de variable desde la lista inferior dentro del texto en edición
    val pendingVar by vm.pendingVariable
    LaunchedEffect(pendingVar) {
        pendingVar?.let { v ->
            when (editing) {
                "confirmation" -> confirmText += v
                "reminder" -> reminderText += v
                else -> { /* nada en edición: se ignora con aviso */ }
            }
            vm.pendingVariable.value = null
        }
    }

    LaunchedEffect(vm.message.value) {
        vm.message.value?.let { snackbar.showSnackbar(it); vm.message.value = null }
    }

    Scaffold(
        topBar = { TopBar(title = "Configuración WhatsApp", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado con identidad verde de WhatsApp
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = WhatsAppGreen.copy(alpha = 0.12f))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = MaterialTheme.shapes.small, color = WhatsAppGreen, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Chat, null, tint = Color.White)
                        }
                    }
                    Column {
                        Text("WhatsApp oficial (wa.me)", fontWeight = FontWeight.Bold, color = WhatsAppGreen)
                        Text(
                            "Los mensajes se preparan y el usuario los envía manualmente. Sin API de pago.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Plantilla de confirmación
            TemplateCard(
                title = "Plantilla de confirmación",
                subtitle = "Se usa al agendar una cita",
                text = confirmText,
                preview = WhatsAppTemplates.render(confirmText, sampleVars()),
                isEditing = editing == "confirmation",
                onEdit = { editing = if (editing == "confirmation") null else "confirmation" },
                onChange = { confirmText = it },
                onSave = {
                    scope.launch {
                        vm.saveConfirmation(context, confirmText)
                        editing = null
                    }
                },
                onInsertVar = { v -> confirmText = insertVar(confirmText, v, editing == "confirmation") },
                accent = WhatsAppGreen
            )

            // Plantilla de recordatorio
            TemplateCard(
                title = "Plantilla de recordatorio",
                subtitle = "Se usa para avisar de la próxima cita",
                text = reminderText,
                preview = WhatsAppTemplates.render(reminderText, sampleVars()),
                isEditing = editing == "reminder",
                onEdit = { editing = if (editing == "reminder") null else "reminder" },
                onChange = { reminderText = it },
                onSave = {
                    scope.launch {
                        vm.saveReminder(context, reminderText)
                        editing = null
                    }
                },
                onInsertVar = { v -> reminderText = insertVar(reminderText, v, editing == "reminder") },
                accent = WhatsAppGreen
            )

            // Variables disponibles
            SectionHeader("Variables disponibles", "Toca para insertar en la plantilla en edición")
            FlowRowCompat(WhatsAppTemplates.VARIABLES) { v ->
                AssistChip(onClick = { vm.insertVariable(v) }, label = { Text(v, style = MaterialTheme.typography.labelSmall) })
            }

            // Restaurar
            OutlinedButton(
                onClick = {
                    scope.launch {
                        vm.restoreDefaults(context)
                        confirmText = WhatsAppTemplates.DEFAULT_CONFIRMATION
                        reminderText = WhatsAppTemplates.DEFAULT_REMINDER
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Restore, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restaurar valores predeterminados")
            }

            Text(
                "Código de país por defecto: +52 (México). Edítalo en el teléfono de cada cliente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TemplateCard(
    title: String,
    subtitle: String,
    text: String,
    preview: String,
    isEditing: Boolean,
    onEdit: () -> Unit,
    onChange: (String) -> Unit,
    onSave: () -> Unit,
    onInsertVar: (String) -> Unit,
    accent: Color
) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onEdit) {
                    Text(if (isEditing) "Cerrar" else "Editar", color = accent)
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onChange,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                )
                // Insertar variables rápidamente
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    WhatsAppTemplates.VARIABLES.take(4).forEach { v ->
                        TextButton(onClick = { onInsertVar(v) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text(v, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    WhatsAppTemplates.VARIABLES.drop(4).forEach { v ->
                        TextButton(onClick = { onInsertVar(v) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text(v, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                    Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar plantilla")
                }
            }

            // Vista previa
            Text("Vista previa", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    preview,
                    Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

private fun sampleVars(): Map<String, String> = mapOf(
    WhatsAppTemplates.VAR_CLIENTE to "Carlos Ruiz",
    WhatsAppTemplates.VAR_NEGOCIO to "Barbería Ejemplo",
    WhatsAppTemplates.VAR_FECHA to "viernes 5 de diciembre",
    WhatsAppTemplates.VAR_HORA to "10:30",
    WhatsAppTemplates.VAR_SERVICIO to "Corte + barba",
    WhatsAppTemplates.VAR_BARBERO to "Miguel",
    WhatsAppTemplates.VAR_PRECIO to "$250.00",
    WhatsAppTemplates.VAR_TELEFONO to "+52 55 1234 5678"
)

private fun insertVar(current: String, variable: String, atEnd: Boolean): String =
    if (atEnd) current + variable else current

/** Fila envolvente de chips de variables. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompat(items: List<String>, content: @Composable (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { content(it) }
    }
}
