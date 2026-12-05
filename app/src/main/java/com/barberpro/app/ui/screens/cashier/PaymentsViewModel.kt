package com.barberpro.app.ui.screens.cashier

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.CashMovementEntity
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.repository.CashRepository
import com.barberpro.app.data.repository.SaleRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = SaleRepository(container)
    private val cashRepo = CashRepository(container)

    val concept = mutableStateOf("")
    val total = mutableStateOf("")
    val method = mutableStateOf("Efectivo")
    val error = mutableStateOf<String?>(null)

    /** Registra la venta; devuelve false si hay error de validación. */
    suspend fun save(): Boolean {
        val t = total.value.toDoubleOrNull() ?: 0.0
        if (t <= 0) { error.value = "El total debe ser mayor a 0"; return false }
        if (concept.value.isBlank()) { error.value = "Escribe un concepto"; return false }
        return try {
            val folio = "V-" + SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date())
            repo.insert(
                SaleEntity(
                    items = concept.value.trim(),
                    subtotal = t,
                    total = t,
                    paymentMethods = "${method.value}:$t",
                    folio = folio
                )
            )
            // Movimiento de caja si hay registro abierto
            try {
                val openReg = cashRepo.getOpen().first()
                if (openReg != null) {
                    cashRepo.addMovement(
                        CashMovementEntity(
                            registerId = openReg.id,
                            type = "SALE",
                            amount = t,
                            description = "${concept.value.trim()} · $folio"
                        )
                    )
                }
            } catch (_: Exception) { }
            error.value = null
            true
        } catch (e: Exception) {
            error.value = "Error al guardar: ${e.message}"
            false
        }
    }
}
