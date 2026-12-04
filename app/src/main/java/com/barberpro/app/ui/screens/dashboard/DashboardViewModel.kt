package com.barberpro.app.ui.screens.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val businessRepo = BusinessRepository(container)

    /**
     * Negocio + bandera "loaded". El flujo de Room emite de forma asíncrona;
     * el estado inicial null NO significa "sin negocio". Solo navegamos al
     * setup cuando el flujo ya emitió y el valor sigue siendo null.
     */
    data class BusinessState(val business: BusinessEntity?, val loaded: Boolean)

    val businessState: StateFlow<BusinessState> = businessRepo.get()
        .map { BusinessState(it, true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessState(null, false))

    val businessName = businessState
        .map { it.business?.name ?: "Barber Pro" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Barber Pro")

    val today = DateUtils.today()

    val todayAppointments = apptRepo.getByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val upcoming = apptRepo.getUpcoming(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val clientsCount = clientRepo.getAll()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingCount = apptRepo.pendingCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val finishedCount = apptRepo.finishedCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val canceledCount = apptRepo.canceledCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
}
