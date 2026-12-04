package com.barberpro.app.ui.screens.appointments

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppointmentDetailViewModel(app: Application, val appointmentId: Long) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)

    private val _appointment = MutableStateFlow<AppointmentEntity?>(null)
    val appointment: StateFlow<AppointmentEntity?> = _appointment

    private val _client = MutableStateFlow<ClientEntity?>(null)
    val client: StateFlow<ClientEntity?> = _client

    private val _services = MutableStateFlow<List<ServiceEntity>>(emptyList())
    val services: StateFlow<List<ServiceEntity>> = _services

    init {
        viewModelScope.launch {
            val a = apptRepo.getById(appointmentId)
            _appointment.value = a
            if (a != null) {
                _client.value = clientRepo.getById(a.clientId)
                val ids = a.serviceIds.split(",").mapNotNull { it.trim().toLongOrNull() }
                _services.value = ids.mapNotNull { serviceRepo.getById(it) }
            }
        }
    }

    fun setStatus(status: String) {
        viewModelScope.launch {
            _appointment.value?.let { a ->
                val updated = a.copy(status = status, updatedAt = System.currentTimeMillis())
                apptRepo.update(updated)
                _appointment.value = updated
            }
        }
    }

    fun cancel() = setStatus("CANCELED")
    fun confirm() = setStatus("CONFIRMED")
    fun start() = setStatus("IN_PROGRESS")
    fun finish() = setStatus("FINISHED")
    fun noShow() = setStatus("NO_SHOW")
}

class AppointmentDetailViewModelFactory(private val appointmentId: Long, private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = context.applicationContext as Application
        @Suppress("UNCHECKED_CAST")
        return AppointmentDetailViewModel(app, appointmentId) as T
    }
}