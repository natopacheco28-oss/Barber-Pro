package com.barberpro.app.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Inicio", Icons.Default.Home)
    object Agenda : Screen("agenda", "Agenda", Icons.Default.CalendarMonth)
    object Clients : Screen("clients", "Clientes", Icons.Default.People)
    object Services : Screen("services", "Servicios", Icons.Default.ContentCut)
    object More : Screen("more", "Más", Icons.Default.Menu)
    // Detail routes
    object DashboardDetail : Screen("dashboard_detail", "Dashboard", Icons.Default.Home)
    object NewAppointment : Screen("new_appointment", "Nueva cita", Icons.Default.Add)
    object AppointmentDetail : Screen("appointment_detail/{id}", "Cita", Icons.Default.Event)
    object ClientDetail : Screen("client_detail/{id}", "Cliente", Icons.Default.Person)
    object NewClient : Screen("new_client", "Nuevo cliente", Icons.Default.PersonAdd)
    object ServiceEdit : Screen("service_edit/{id}", "Servicio", Icons.Default.Edit)
    object NewService : Screen("new_service", "Nuevo servicio", Icons.Default.Add)
    object BarberManage : Screen("barbers", "Barberos", Icons.Default.ContentCut)
    object Loyalty : Screen("loyalty", "Fidelidad", Icons.Default.Star)
    object Rewards : Screen("rewards", "Recompensas", Icons.Default.CardGiftcard)
    object Cashier : Screen("cashier", "Caja", Icons.Default.PointOfSale)
    object Payments : Screen("payments", "Pagos", Icons.Default.Payments)
    object SalesHistory : Screen("sales_history", "Ventas", Icons.Default.Receipt)
    object Reports : Screen("reports", "Reportes", Icons.Default.BarChart)
    object Commissions : Screen("commissions", "Comisiones", Icons.Default.Payments)
    object Notifications : Screen("notifications", "Notificaciones", Icons.Default.Notifications)
    object WhatsAppSettings : Screen("whatsapp_settings", "WhatsApp", Icons.Default.Chat)
    object PrinterSettings : Screen("printer_settings", "Impresoras", Icons.Default.Print)
    object TicketCustomization : Screen("ticket_custom", "Tickets", Icons.Default.Receipt)
    object Settings : Screen("settings", "Ajustes", Icons.Default.Settings)
    object Backup : Screen("backup", "Respaldo", Icons.Default.Backup)
    object QuickAttention : Screen("quick_attention", "Atención rápida", Icons.Default.Bolt)
    object Onboarding : Screen("onboarding", "Bienvenida", Icons.Default.WavingHand)
    object InitialSetup : Screen("initial_setup", "Configuración", Icons.Default.Build)
}

val bottomNavItems = listOf(Screen.Home, Screen.Agenda, Screen.Clients, Screen.Services, Screen.More)

/**
 * Ancho a partir del cual se usa NavigationRail (tablets / horizontal).
 * Por debajo: navegación inferior en teléfonos.
 */
private val RailBreakpoint = 600.dp

@Composable
fun BarberProNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val isTopLevel = currentRoute in bottomNavItems.map { it.route }

    BoxWithConstraints {
        val useRail = maxWidth >= RailBreakpoint
        if (useRail) {
            // Tablet / horizontal: NavigationRail lateral, el contenido no queda tapado.
            Row(Modifier.fillMaxSize()) {
                if (isTopLevel) {
                    NavigationRail {
                        bottomNavItems.forEach { screen ->
                            NavigationRailItem(
                                selected = currentRoute == screen.route,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(screen.icon, contentDescription = screen.label) },
                                label = { Text(screen.label) }
                            )
                        }
                    }
                }
                AppNavHost(navController, Modifier.weight(1f).fillMaxSize())
            }
        } else {
            // Teléfono: barra inferior solo en destinos de nivel superior.
            Scaffold(
                bottomBar = {
                    if (isTopLevel) BottomBar(navController)
                }
            ) { padding ->
                AppNavHost(navController, Modifier.padding(padding).fillMaxSize())
            }
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) { com.barberpro.app.ui.screens.dashboard.DashboardScreen(navController) }
        composable(Screen.Agenda.route) { com.barberpro.app.ui.screens.appointments.AgendaScreen(navController) }
        composable(Screen.Clients.route) { com.barberpro.app.ui.screens.clients.ClientsScreen(navController) }
        composable(Screen.Services.route) { com.barberpro.app.ui.screens.services.ServicesScreen(navController) }
        composable(Screen.More.route) { com.barberpro.app.ui.screens.more.MoreScreen(navController) }

        composable(Screen.NewAppointment.route) { com.barberpro.app.ui.screens.appointments.NewAppointmentScreen(navController) }
        composable(
            Screen.AppointmentDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStack ->
            val id = backStack.arguments?.getLong("id") ?: 0L
            com.barberpro.app.ui.screens.appointments.AppointmentDetailScreen(navController, id)
        }
        composable(Screen.NewClient.route) { com.barberpro.app.ui.screens.clients.NewClientScreen(navController) }
        composable(
            Screen.ClientDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStack ->
            val id = backStack.arguments?.getLong("id") ?: 0L
            com.barberpro.app.ui.screens.clients.ClientDetailScreen(navController, id)
        }
        composable(Screen.NewService.route) { com.barberpro.app.ui.screens.services.NewServiceScreen(navController) }
        composable(
            Screen.ServiceEdit.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStack ->
            val id = backStack.arguments?.getLong("id") ?: 0L
            com.barberpro.app.ui.screens.services.ServiceEditScreen(navController, id)
        }
        composable(Screen.BarberManage.route) { com.barberpro.app.ui.screens.barbers.BarbersScreen(navController) }
        composable(Screen.Loyalty.route) { com.barberpro.app.ui.screens.loyalty.LoyaltyScreen(navController) }
        composable(Screen.Rewards.route) { com.barberpro.app.ui.screens.loyalty.RewardsScreen(navController) }
        composable(Screen.Cashier.route) { com.barberpro.app.ui.screens.cashier.CashierScreen(navController) }
        composable(Screen.Payments.route) { com.barberpro.app.ui.screens.cashier.PaymentsScreen(navController) }
        composable(Screen.SalesHistory.route) { com.barberpro.app.ui.screens.cashier.SalesHistoryScreen(navController) }
        composable(Screen.Reports.route) { com.barberpro.app.ui.screens.reports.ReportsScreen(navController) }
        composable(Screen.Commissions.route) { com.barberpro.app.ui.screens.commissions.CommissionsScreen(navController) }
        composable(Screen.Notifications.route) { com.barberpro.app.ui.screens.notifications.NotificationsScreen(navController) }
        composable(Screen.WhatsAppSettings.route) { com.barberpro.app.ui.screens.whatsapp.WhatsAppSettingsScreen(navController) }
        composable(Screen.PrinterSettings.route) { com.barberpro.app.ui.screens.printers.PrinterSettingsScreen(navController) }
        composable(Screen.TicketCustomization.route) { com.barberpro.app.ui.screens.printers.TicketCustomizationScreen(navController) }
        composable(Screen.Settings.route) { com.barberpro.app.ui.screens.settings.SettingsScreen(navController) }
        composable(Screen.Backup.route) { com.barberpro.app.ui.screens.backup.BackupScreen(navController) }
        composable(Screen.QuickAttention.route) { com.barberpro.app.ui.screens.quickattention.QuickAttentionScreen(navController) }
        composable(Screen.Onboarding.route) { com.barberpro.app.ui.screens.onboarding.OnboardingScreen(navController) }
        composable(Screen.InitialSetup.route) { com.barberpro.app.ui.screens.onboarding.InitialSetupScreen(navController) }
    }
}

@Composable
fun BottomBar(navController: NavHostController) {
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    NavigationBar {
        bottomNavItems.forEach { screen ->
            NavigationBarItem(
                selected = current == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(screen.icon, contentDescription = screen.label) },
                label = { Text(screen.label) }
            )
        }
    }
}
