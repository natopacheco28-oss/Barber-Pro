package com.barberpro.app.ui.screens.barbers

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BarberRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BarbersViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = BarberRepository(container)
    private val apptRepo = AppointmentRepository(container)

    val barbers: StateFlow<List<BarberEntity>> = repo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCount: StateFlow<Int> = barbers.map { list -> list.count { it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _appointments = MutableStateFlow<List<AppointmentEntity>>(emptyList())
    val appointments: StateFlow<List<AppointmentEntity>> = _appointments

    init {
        viewModelScope.launch { apptRepo.getAll().collect { _appointments.value = it } }
    }

    // ── Estadísticas reales por barbero ──
    data class BarberStats(val finished: Int, val revenue: Double)

    fun statsFor(barberId: Long): BarberStats {
        val list = _appointments.value.filter { it.barberId == barberId && it.status == "FINISHED" }
        return BarberStats(list.size, list.sumOf { it.price - it.discount })
    }

    fun save(b: BarberEntity) {
        viewModelScope.launch {
            if (b.id == 0L) repo.insert(b) else repo.update(b)
        }
    }

    fun toggleActive(b: BarberEntity) {
        viewModelScope.launch { repo.update(b.copy(isActive = !b.isActive)) }
    }

    fun delete(b: BarberEntity) {
        viewModelScope.launch { repo.delete(b) }
    }
}
