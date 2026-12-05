package com.barberpro.app.ui.screens.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BarberRepository
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.SaleRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val businessRepo = BusinessRepository(container)
    private val saleRepo = SaleRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val barberRepo = BarberRepository(container)

    data class BusinessState(val business: BusinessEntity?, val loaded: Boolean)

    val businessState: StateFlow<BusinessState> = businessRepo.get()
        .map { BusinessState(it, true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessState(null, false))

    val businessName = businessState
        .map { it.business?.name ?: "BARBER PRO" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "BARBER PRO")

    val today = DateUtils.today()

    val todayAppointments = apptRepo.getByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Próximas citas (hoy y futuro, sin canceladas). */
    val upcoming = apptRepo.getUpcoming(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clientsCount = clientRepo.getAll()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingCount = apptRepo.pendingCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val confirmedCount = apptRepo.confirmedCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val finishedCount = apptRepo.finishedCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val canceledCount = apptRepo.canceledCountByDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Ingresos del día (ventas reales de hoy). */
    val todayIncome: StateFlow<Double> = flow {
        while (true) {
            val start = LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            emit(saleRepo.totalByRange(start, System.currentTimeMillis()))
            kotlinx.coroutines.delay(60_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Mapas para resolver nombres en la UI.
    val clientsMap: StateFlow<Map<Long, ClientEntity>> = clientRepo.getAll()
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val servicesMap: StateFlow<Map<Long, ServiceEntity>> = serviceRepo.getAll()
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val barbersMap: StateFlow<Map<Long, BarberEntity>> = barberRepo.getAll()
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun serviceNamesOf(a: AppointmentEntity): String =
        a.serviceIds.split(",").mapNotNull { it.trim().toLongOrNull() }
            .mapNotNull { servicesMap.value[it]?.name }
            .joinToString(", ")
            .ifBlank { "Servicio" }

    fun greeting(): String {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            h < 12 -> "Buenos días"
            h < 19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
}
