package com.barberpro.app.ui.screens.cashier

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.repository.SaleRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = SaleRepository(container)

    val concept = mutableStateOf("")
    val total = mutableStateOf("")
    val method = mutableStateOf("Efectivo")

    suspend fun save() {
        val t = total.value.toDoubleOrNull() ?: 0.0
        val folio = "V-${SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date())}"
        repo.insert(SaleEntity(items = concept.value, subtotal = t, total = t, paymentMethods = "${method.value}:$t", folio = folio))
    }
}