package com.barberpro.app.ui.screens.loyalty

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.CardContainer
import com.barberpro.app.ui.components.InitialsAvatar
import com.barberpro.app.ui.components.SectionHeader
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.ui.theme.BpDeepBlue
import com.barberpro.app.ui.theme.BpElectricBlue
import com.barberpro.app.ui.theme.BpGold
import com.barberpro.app.ui.navigation.Screen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoyaltyScreen(navController: NavController) {
    val vm: LoyaltyViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val rule by vm.rule.collectAsState()
    val topClients by vm.topClients.collectAsState()
    val pointsPerVisit by vm.pointsPerVisit
    val pointsPerPeso by vm.pointsPerPeso
    val pointValue by vm.pointValue
    val minRedeem by vm.minRedeem
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm.message.value) {
        vm.message.value?.let { snackbar.showSnackbar(it); vm.message.value = null }
    }

    Scaffold(
        topBar = { TopBar(title = "Fidelidad", onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta principal destacada
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(BpDeepBlue, BpElectricBlue)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Star, null, tint = BpGold, modifier = Modifier.size(22.dp))
                            Text("Programa de puntos", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            "$pointsPerVisit pts / visita",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "+$pointsPerPeso pts por cada peso gastado",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Recompensas
            SectionHeader("Recompensas", trailing = {
                TextButton(onClick = { navController.navigate(Screen.Rewards.route) }) { Text("Administrar") }
            })
            CardContainer(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = MaterialTheme.shapes.small, color = BpGold.copy(alpha = 0.15f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.CardGiftcard, null, tint = BpGold) }
                    }
                    Column {
                        Text("Catálogo de recompensas", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Canjea puntos por descuentos y servicios gratis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Configuración de reglas con descripciones
            SectionHeader("Reglas de acumulación")
            RuleField(
                label = "Puntos por visita",
                value = pointsPerVisit,
                onValueChange = { vm.pointsPerVisit.value = it },
                help = "Puntos que gana el cliente cada vez que completa una visita."
            )
            RuleField(
                label = "Puntos por peso gastado",
                value = pointsPerPeso,
                onValueChange = { vm.pointsPerPeso.value = it },
                help = "Puntos adicionales por cada peso de la cuenta (ej. 0.5 = 1 punto cada $2)."
            )
            RuleField(
                label = "Valor de cada punto",
                value = pointValue,
                onValueChange = { vm.pointValue.value = it },
                help = "Cuánto vale 1 punto en dinero al momento de canjear."
            )
            RuleField(
                label = "Mínimo para canjear",
                value = minRedeem,
                onValueChange = { vm.minRedeem.value = it },
                help = "Puntos mínimos que el cliente debe tener antes de poder canjear."
            )

            Button(
                onClick = { scope.launch { vm.save() } },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Guardar configuración") }

            // Top clientes
            if (topClients.isNotEmpty()) {
                SectionHeader("Clientes con más puntos")
                topClients.forEachIndexed { i, c ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${i + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(20.dp))
                            InitialsAvatar(c.fullName, background = if (i == 0) BpGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primaryContainer)
                            Column(Modifier.weight(1f)) {
                                Text(c.fullName, fontWeight = FontWeight.SemiBold)
                                Text("${c.visits} visitas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = MaterialTheme.shapes.small, color = BpGold.copy(alpha = 0.15f)) {
                                Text(
                                    "${c.points} pts",
                                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    fontWeight = FontWeight.Bold,
                                    color = BpGold
                                )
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
private fun RuleField(label: String, value: String, onValueChange: (String) -> Unit, help: String) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
