package com.barberpro.app.ui.screens.backup

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // nada automático
    }

    Scaffold(
        topBar = { TopBar(title = "Respaldo", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CardContainer(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Backup, null, tint = MaterialTheme.colorScheme.primary) }
                    }
                    Column {
                        Text("Respaldo de la base de datos", fontWeight = FontWeight.Bold)
                        Text(
                            "Copia el archivo barberpro.db a una carpeta segura.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SectionHeader("Acciones")

            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val result = withContext(Dispatchers.IO) { exportDatabase(context) }
                            snackbar.showSnackbar(result)
                        } catch (e: Exception) {
                            snackbar.showSnackbar("Error al exportar: ${e.message}")
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.SaveAlt, null)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Exportar respaldo (.db)")
            }

            OutlinedButton(
                onClick = {
                    // Abre el gestor de archivos para que el usuario elija dónde guardar
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_TITLE, "barberpro_backup_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.db")
                    }
                    try { context.startActivity(intent) } catch (_: Exception) {
                        scope.launch { snackbar.showSnackbar("No hay gestor de archivos disponible") }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text("Guardar copia con…") }

            Text(
                "Consejo: guarda también la carpeta de logos (archivos privados de la app) si quieres conservar el logotipo de los tickets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Copia la base de datos a Download/ (o a los archivos externos de la app)
 * y devuelve un mensaje legible.
 */
private fun exportDatabase(context: Context): String {
    val db = context.getDatabasePath("barberpro.db")
    if (!db.exists()) return "La base de datos aún no existe."
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val name = "barberpro_backup_$stamp.db"

    // 1) API 29+: carpeta pública Download vía MediaStore
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        try {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "Download")
                put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            )
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    db.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                return "Respaldo guardado en Descargas: $name"
            }
        } catch (_: Exception) { /* continúa al fallback */ }
    }

    // 2) Fallback: archivos externos privados de la app (sin permisos)
    return try {
        val dir = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }
        val dest = File(dir, name)
        db.copyTo(dest, overwrite = true)
        "Respaldo guardado en: ${dest.absolutePath}"
    } catch (e: Exception) {
        // 3) Último recurso: almacenamiento privado
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val dest = File(dir, name)
        db.copyTo(dest, overwrite = true)
        "Respaldo guardado (privado): ${dest.absolutePath}"
    }
}
