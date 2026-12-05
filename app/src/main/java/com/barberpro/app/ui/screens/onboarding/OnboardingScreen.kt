package com.barberpro.app.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.barberpro.app.R
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.navigation.Screen

@Composable
fun OnboardingScreen(navController: NavController) {
    Scaffold(topBar = { TopBar(title = "Bienvenida") }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_bp_logo),
                contentDescription = "BARBER PRO",
                modifier = Modifier.size(120.dp).clip(CircleShape)
            )
            Spacer(Modifier.height(20.dp))
            Text("BARBER PRO", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Administración profesional de barberías: citas, clientes, caja, fidelidad e impresión de tickets.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = { navController.navigate(Screen.InitialSetup.route) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Comenzar")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } } }) {
                Text("Saltar por ahora")
            }
        }
    }
}
