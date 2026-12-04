package com.barberpro.app.ui.screens.appointments

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BarberRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NewAppointmentViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val barberRepo = BarberRepository(container)

    val clients = MutableStateFlow<List<ClientEntity>>(emptyList())
    val services = MutableStateFlow<List<ServiceEntity>>(emptyList())
    val barbers = MutableStateFlow<List<com.barberpro.app.data.local.entities.BarberEntity>>(emptyList())

    val selectedClientId = mutableStateOf<Long?>(null)
    val selectedServiceIds = mutableStateOf<Set<Long>>(emptySet())
    val selectedBarberId = mutableStateOf<Long?>(null)
    val date = mutableStateOf(DateUtils.today())
    val startTime = mutableStateOf("09:00")
    val observations = mutableStateOf("")
    val discount = mutableStateOf("0")

    init {
        viewModelScope.launch {
            clientRepo.getAll().collect { clients.value = it }
            serviceRepo.getActive().collect { services.value = it }
            barberRepo.getActive().collect { barbers.value = it }
        }
    }

    val totalPrice: Double
        get() = services.value.filter { it.id in selectedServiceIds.value }.sumOf { it.price }

    val totalDuration: Int
        get() = services.value.filter { it.id in selectedServiceIds.value }.sumOf { it.durationMinutes }

    suspend fun save(): Boolean {
        val cid = selectedClientId.value ?: return false
        val bid = selectedBarberId.value ?: return false
        if (selectedServiceIds.value.isEmpty()) return false
        val ids = selectedServiceIds.value.joinToString(",")
        val endTime = DateUtils.addMinutes(startTime.value, totalDuration)
        val conflicts = apptRepo.findConflicts(bid, date.value, startTime.value, endTime)
        if (conflicts.isNotEmpty()) return false
        apptRepo.insert(AppointmentEntity(
            clientId = cid,
            barberId = bid,
            serviceIds = ids,
            date = date.value,
            startTime = startTime.value,
            endTime = endTime,
            durationMinutes = totalDuration,
            price = totalPrice,
            discount = discount.value.toDoubleOrNull() ?: 0.0,
            observations = observations.value
        ))
        return true
    }
}