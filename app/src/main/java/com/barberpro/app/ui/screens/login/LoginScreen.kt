package com.barberpro.app.ui.screens.login

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.util.AuthManager
import kotlinx.coroutines.launch

class LoginViewModel(app: Application) : AndroidViewModel(app) {
    val username = mutableStateOf("")
    val password = mutableStateOf("")
    val remember = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    val loading = mutableStateOf(false)

    init {
        // Precarga el usuario y la contraseña si el usuario marcó "Recordar".
        viewModelScope.launch {
            runCatching { AuthManager.rememberedCredentials(getApplication()) }
                .getOrNull()
                ?.let { (user, pass) ->
                    username.value = user
                    password.value = pass
                    remember.value = true
                }
        }
    }

    fun login(context: android.content.Context, onSuccess: () -> Unit) {
        val user = username.value.trim()
        val pass = password.value
        if (user.isBlank() || pass.isBlank()) {
            error.value = "Ingresa usuario y contraseña"
            return
        }
        loading.value = true
        viewModelScope.launch {
            val ok = AuthManager.login(context, user, pass)
            loading.value = false
            if (ok) {
                // Solo se guarda después de un acceso correcto.
                if (remember.value) {
                    runCatching { AuthManager.rememberCredentials(context, user, pass) }
                } else {
                    runCatching { AuthManager.clearRememberedCredentials(context) }
                }
                error.value = null
                onSuccess()
            } else {
                error.value = "Usuario o contraseña incorrectos"
            }
        }
    }
}

@Composable
fun LoginScreen(onSuccess: () -> Unit) {
    val context = LocalContext.current
    val vm = androidx.lifecycle.viewmodel.compose.viewModel<LoginViewModel>()
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Barber Pro", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Acceso al sistema",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(
                value = vm.username.value,
                onValueChange = { vm.username.value = it },
                label = { Text("Usuario") },
                leadingIcon = { Icon(Icons.Default.Person, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.password.value,
                onValueChange = { vm.password.value = it },
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.remember.value = !vm.remember.value }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = vm.remember.value,
                    onCheckedChange = { vm.remember.value = it }
                )
                Text("Recordar usuario y contraseña", style = MaterialTheme.typography.bodyMedium)
            }
            vm.error.value?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.login(context, onSuccess) },
                enabled = !vm.loading.value,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                if (vm.loading.value) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text("Entrar")
            }
        }
    }
}
