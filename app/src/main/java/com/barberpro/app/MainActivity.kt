package com.barberpro.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.barberpro.app.ui.navigation.BarberProNavHost
import com.barberpro.app.ui.screens.login.LoginScreen
import com.barberpro.app.ui.theme.BarberProTheme
import com.barberpro.app.util.AuthManager

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 13+: permiso de notificaciones para recordatorios de citas.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            BarberProTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val loggedIn by AuthManager.sessionFlow(this@MainActivity).collectAsState(initial = null)
                    when (loggedIn) {
                        true -> BarberProNavHost()
                        false -> LoginScreen(onSuccess = { /* sessionFlow se actualiza solo */ })
                        null -> Unit // aún leyendo la sesión
                    }
                }
            }
        }
    }
}
