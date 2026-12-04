package com.barberpro.app.ui.screens.cashier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.CashRegisterEntity
import com.barberpro.app.data.repository.CashRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CashierViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = CashRepository(container)
    val registers: StateFlow<List<CashRegisterEntity>> = repo.getAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val openRegister: StateFlow<CashRegisterEntity?> = repo.getOpen().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun open(amount: Double) {
        viewModelScope.launch { repo.insert(CashRegisterEntity(openedAt = System.currentTimeMillis(), openingAmount = amount, status = "OPEN")) }
    }
    fun close(reg: CashRegisterEntity, closing: Double, expected: Double) {
        viewModelScope.launch {
            repo.update(reg.copy(closedAt = System.currentTimeMillis(), closingAmount = closing, expectedAmount = expected, difference = closing - expected, status = "CLOSED"))
        }
    }
}