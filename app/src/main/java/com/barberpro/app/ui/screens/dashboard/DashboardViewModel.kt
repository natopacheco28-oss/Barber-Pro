package com.barberpro.app.ui.screens.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val businessRepo = BusinessRepository(container)

    val businessName = businessRepo.get().map { it?.name ?: "Barber Pro" }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Barber Pro")
    val today = DateUtils.today()

    val todayAppointments = apptRepo.getByDate(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val upcoming = apptRepo.getUpcoming(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val clientsCount = clientRepo.getAll().map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val clientCountFlow = clientRepo.getAll()

    val pendingCount = combine(apptRepo.pendingCountByDate(today), flowOf(0)) { a, _ -> a }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val finishedCount = apptRepo.finishedCountByDate(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val canceledCount = apptRepo.canceledCountByDate(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        // ensure business row exists
        viewModelScope.launch {
            val b = businessRepo.get().firstOrNull()
            if (b == null) businessRepo.upsert(com.barberpro.app.data.local.entities.BusinessEntity())
        }
    }
}