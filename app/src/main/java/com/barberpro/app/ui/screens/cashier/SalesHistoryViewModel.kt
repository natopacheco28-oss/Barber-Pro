package com.barberpro.app.ui.screens.cashier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.repository.SaleRepository
import kotlinx.coroutines.flow.*

class SalesHistoryViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = SaleRepository(container)
    val sales: StateFlow<List<SaleEntity>> = repo.getAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}