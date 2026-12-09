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
import com.barberpro.app.data.repository.LoyaltyRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.NotificationHelper
import com.barberpro.app.util.NotificationPrefs
import com.barberpro.app.util.ReminderScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppointmentDetailViewModel(app: Application, val appointmentId: Long) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val loyaltyRepo = LoyaltyRepository(container)
    private val context: Context get() = getApplication<Application>()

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
            val current = _appointment.value ?: return@launch
            if (current.status == status) return@launch
            val previous = current.status
            val updated = current.copy(status = status, updatedAt = System.currentTimeMillis())
            apptRepo.update(updated)
            _appointment.value = updated

            val clientName = _client.value?.fullName ?: "Cliente"
            when (status) {
                "CANCELED" -> {
                    // Cancelar recordatorios pendientes + avisar.
                    ReminderScheduler.cancel(context, current.id)
                    NotificationHelper.showInfo(
                        context, "Cita cancelada",
                        "$clientName · ${DateUtils.formatDateTime(current.date, current.startTime)}",
                        appointmentId = current.id, type = "APPOINTMENT"
                    )
                }
                "FINISHED" -> {
                    // Puntos de fidelidad: solo en la transición real a FINISHED
                    // (evita duplicar si se pulsa dos veces).
                    if (previous != "FINISHED") awardLoyaltyPoints(updated)
                    NotificationHelper.showInfo(
                        context, "Cita finalizada",
                        "$clientName · ${DateUtils.formatDateTime(current.date, current.startTime)}",
                        appointmentId = current.id, type = "APPOINTMENT"
                    )
                }
                else -> {
                    // Reprogramar recordatorio con la configuración vigente.
                    val settings = NotificationPrefs.settings(context).first()
                    if (settings.enabled && status != "CANCELED") {
                        ReminderScheduler.schedule(
                            context, updated.id, clientName,
                            _services.value.joinToString(", ") { it.name },
                            updated.date, updated.startTime, settings.minutesBefore
                        )
                    }
                    NotificationHelper.log(
                        context, "APPOINTMENT",
                        "Cita actualizada: $status",
                        "$clientName · ${DateUtils.formatDateTime(updated.date, updated.startTime)}",
                        appointmentId = updated.id
                    )
                }
            }
        }
    }

    /** Suma puntos por visita/gasto según la regla activa de fidelidad. */
    private suspend fun awardLoyaltyPoints(a: AppointmentEntity) {
        try {
            val business = com.barberpro.app.data.repository.BusinessRepository(container).get().firstOrNull()
            if (business?.loyaltyEnabled != true) return
            val rule = loyaltyRepo.getActiveRule().firstOrNull() ?: return
            val client = clientRepo.getById(a.clientId) ?: return
            val spent = a.price - a.discount
            val earned = rule.pointsPerVisit + (spent * rule.pointsPerPeso).toInt()
            if (earned <= 0 && rule.pointsPerVisit <= 0) return
            clientRepo.update(
                client.copy(
                    visits = client.visits + 1,
                    totalSpent = client.totalSpent + spent,
                    points = client.points + earned
                )
            )
            if (earned > 0) {
                NotificationHelper.log(
                    context, "SYSTEM",
                    "+$earned puntos para ${client.fullName}",
                    "Programa de fidelidad",
                    appointmentId = a.id, clientId = client.id
                )
            }
        } catch (_: Exception) { }
    }

    fun cancel() { viewModelScope.launch { setStatus("CANCELED") } }
    fun confirm() { viewModelScope.launch { setStatus("CONFIRMED") } }
    fun start() { viewModelScope.launch { setStatus("IN_PROGRESS") } }
    fun finish() { viewModelScope.launch { setStatus("FINISHED") } }
    fun noShow() { viewModelScope.launch { setStatus("NO_SHOW") } }
}

class AppointmentDetailViewModelFactory(private val appointmentId: Long, private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = context.applicationContext as Application
        @Suppress("UNCHECKED_CAST")
        return AppointmentDetailViewModel(app, appointmentId) as T
    }
}
