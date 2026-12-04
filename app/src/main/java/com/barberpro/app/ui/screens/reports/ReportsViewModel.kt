package com.barberpro.app.ui.screens.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.repository.SaleRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ReportsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = SaleRepository(container)

    private val now = System.currentTimeMillis()
    private val dayStart = now - (now % 86400000L)
    private val weekStart = dayStart - 6L * 86400000L
    private val monthStart = dayStart - 29L * 86400000L

    val todayTotal = MutableStateFlow(0.0)
    val weekTotal = MutableStateFlow(0.0)
    val monthTotal = MutableStateFlow(0.0)

    init {
        viewModelScope.launch {
            todayTotal.value = repo.totalByRange(dayStart, now)
            weekTotal.value = repo.totalByRange(weekStart, now)
            monthTotal.value = repo.totalByRange(monthStart, now)
        }
    }
}