package com.barberpro.app.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import com.barberpro.app.ui.components.TopBar
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(navController: NavController) {
    val vm: SettingsViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            // Copia la imagen a almacenamiento privado de la app
            scope.launch {
                try {
                    val dir = File(context.filesDir, "logos").apply { mkdirs() }
                    val dest = File(dir, "logo_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    vm.setLogo(dest.absolutePath)
                    snackbarHostState.showSnackbar("Logo actualizado")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("No se pudo guardar el logo: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(vm.message.value) {
        vm.message.value?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    Scaffold(
        topBar = { TopBar(title = "Ajustes del negocio", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Datos del taller", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // Logo
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val logoBitmap = remember(vm.logoPath.value) { vm.logoPath.value?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap,
                        contentDescription = "Logo",
                        modifier = Modifier.size(72.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Surface(modifier = Modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                Column {
                    Text("Logo del negocio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Se muestra en tickets y encabezados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.height(40.dp)) {
                            Icon(Icons.Default.AddPhotoAlternate, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Seleccionar")
                        }
                        if (vm.logoPath.value != null) {
                            TextButton(onClick = { vm.setLogo(null) }, modifier = Modifier.height(40.dp)) { Text("Quitar") }
                        }
                    }
                }
            }

            HorizontalDivider()
            OutlinedTextField(value = vm.name.value, onValueChange = { vm.name.value = it }, label = { Text("Nombre comercial") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.address.value, onValueChange = { vm.address.value = it }, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.phone.value, onValueChange = { vm.phone.value = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.whatsapp.value, onValueChange = { vm.whatsapp.value = it }, label = { Text("WhatsApp") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.email.value, onValueChange = { vm.email.value = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider()
            Text("Operación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = vm.currency.value, onValueChange = { vm.currency.value = it }, label = { Text("Moneda") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.taxRate.value, onValueChange = { vm.taxRate.value = it }, label = { Text("IVA %") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = vm.defaultDuration.value,
                onValueChange = { vm.defaultDuration.value = it },
                label = { Text("Duración predeterminada (min)") },
                supportingText = { Text("Se usa cuando un servicio no define duración. La cita dura la suma de sus servicios; no se agrega tiempo extra.") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = vm.openTime.value, onValueChange = { vm.openTime.value = it }, label = { Text("Hora apertura (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.closeTime.value, onValueChange = { vm.closeTime.value = it }, label = { Text("Hora cierre (HH:mm)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vm.workingDays.value, onValueChange = { vm.workingDays.value = it }, label = { Text("Días laborables (1=Lun..7=Dom)") }, modifier = Modifier.fillMaxWidth())

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fidelidad activa", modifier = Modifier.weight(1f))
                Switch(checked = vm.loyaltyEnabled.value, onCheckedChange = { vm.loyaltyEnabled.value = it })
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { scope.launch { vm.save() } },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !vm.saving.value
            ) {
                if (vm.saving.value) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Save, null)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Guardar cambios")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}