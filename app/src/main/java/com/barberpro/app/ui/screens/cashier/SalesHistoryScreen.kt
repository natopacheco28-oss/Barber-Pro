package com.barberpro.app.ui.screens.cashier

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.barberpro.app.ui.components.TopBar
import com.barberpro.app.util.CurrencyFmt
import com.barberpro.app.util.DateUtils

@Composable
fun SalesHistoryScreen(navController: NavController) {
    val vm: SalesHistoryViewModel = viewModel()
    val sales by vm.sales.collectAsState()

    Scaffold(topBar = { TopBar(title = "Historial de ventas", onBack = { navController.popBackStack() }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sales) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.folio, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text(s.items, style = MaterialTheme.typography.bodySmall)
                        Text(
                            DateUtils.formatTimestamp(s.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(CurrencyFmt.format(s.total), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
            }
        }
    }
}