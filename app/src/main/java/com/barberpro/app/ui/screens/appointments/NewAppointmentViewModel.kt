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
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.NotificationHelper
import com.barberpro.app.util.NotificationPrefs
import com.barberpro.app.util.ReminderScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NewAppointmentViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val apptRepo = AppointmentRepository(container)
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val barberRepo = BarberRepository(container)
    private val businessRepo = BusinessRepository(container)

    val clients = MutableStateFlow<List<ClientEntity>>(emptyList())
    val services = MutableStateFlow<List<ServiceEntity>>(emptyList())
    val barbers = MutableStateFlow<List<com.barberpro.app.data.local.entities.BarberEntity>>(emptyList())

    val selectedClientId = mutableStateOf<Long?>(null)
    val clientQuery = MutableStateFlow("")
    val selectedServiceIds = mutableStateOf<Set<Long>>(emptySet())
    val selectedBarberId = mutableStateOf<Long?>(null)
    val date = mutableStateOf(DateUtils.today())
    val startTime = mutableStateOf("09:00")
    val observations = mutableStateOf("")
    val discount = mutableStateOf("0")
    val error = mutableStateOf<String?>(null)

    /**
     * Sugerencias de clientes: solo aparecen mientras se escribe un nombre o
     * teléfono. No se despliega la lista completa de clientes registrados.
     */
    val clientSuggestions: StateFlow<List<ClientEntity>> =
        combine(clientQuery, clients) { q, list ->
            val term = q.trim()
            if (term.isBlank()) {
                emptyList()
            } else {
                list.asSequence()
                    .filter { it.fullName.contains(term, true) || it.phone.contains(term, true) }
                    .sortedBy { if (it.fullName.startsWith(term, true)) 0 else 1 }
                    .take(5)
                    .toList()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onClientQueryChange(text: String) {
        clientQuery.value = text
        selectedClientId.value = null
        error.value = null
    }

    fun selectClient(client: ClientEntity) {
        selectedClientId.value = client.id
        clientQuery.value = client.fullName
        error.value = null
    }

    /** Duración predeterminada de Ajustes (respaldo cuando un servicio no define duración válida). */
    private var defaultDuration: Int = 30

    init {
        // Cargas INDEPENDIENTES: antes se ejecutaban en secuencia dentro de una
        // sola corrutina y los dos últimos listados nunca se cargaban.
        // runCatching: un fallo de datos no debe cerrar la app.
        viewModelScope.launch {
            runCatching { clientRepo.getAll().collect { clients.value = it } }
        }
        viewModelScope.launch {
            runCatching { serviceRepo.getActive().collect { services.value = it } }
        }
        viewModelScope.launch {
            runCatching { barberRepo.getActive().collect { barbers.value = it } }
        }
        viewModelScope.launch {
            runCatching {
                businessRepo.get().firstOrNull()?.let { defaultDuration = it.defaultAppointmentDuration }
            }
        }
    }

    val totalPrice: Double
        get() = services.value.filter { it.id in selectedServiceIds.value }.sumOf { it.price }

    /**
     * Duración = suma de las duraciones de los servicios seleccionados.
     * Si un servicio no tiene duración válida (<=0) se usa la duración
     * predeterminada de Ajustes. No se agrega ningún buffer.
     */
    val totalDuration: Int
        get() {
            val selected = services.value.filter { it.id in selectedServiceIds.value }
            if (selected.isEmpty()) return 0
            return selected.sumOf { s ->
                if (s.durationMinutes > 0) s.durationMinutes else defaultDuration
            }
        }

    suspend fun save(): Boolean {
        val cid = selectedClientId.value ?: run { error.value = "Selecciona un cliente"; return false }
        val bid = selectedBarberId.value ?: run { error.value = "Selecciona un barbero"; return false }
        if (selectedServiceIds.value.isEmpty()) {
            error.value = "Selecciona al menos un servicio"
            return false
        }
        val duration = totalDuration
        if (duration <= 0) {
            error.value = "La duración de la cita debe ser mayor a 0"
            return false
        }
        // Valida fecha y hora ANTES de calcular el fin: un texto inválido
        // (por ejemplo "02 pm") ya no debe cerrar la app.
        val dateText = date.value.trim()
        if (!DateUtils.isValidDate(dateText)) {
            error.value = "La fecha no es válida. Usa el formato AAAA-MM-DD (ejemplo: 2026-12-08)"
            return false
        }
        val startText = DateUtils.normalizeTime(startTime.value)
        if (startText == null) {
            error.value = "La hora no es válida. Usa el formato de 12 horas (ejemplo: 6:05 PM) o 24 horas (ejemplo: 18:05)"
            return false
        }
        val ids = selectedServiceIds.value.joinToString(",")
        val endTime = DateUtils.addMinutes(startText, duration)
        val conflicts = apptRepo.findConflicts(bid, dateText, startText, endTime)
        if (conflicts.isNotEmpty()) {
            error.value = "El barbero ya tiene una cita en ese horario"
            return false
        }
        val newId = apptRepo.insert(
            AppointmentEntity(
                clientId = cid,
                barberId = bid,
                serviceIds = ids,
                date = dateText,
                startTime = startText,
                endTime = endTime,
                durationMinutes = duration,
                price = totalPrice,
                discount = discount.value.toDoubleOrNull() ?: 0.0,
                observations = observations.value
            )
        )

        // Notificación de cita nueva + recordatorio programado. La cita ya
        // quedó guardada: si el aviso o la alarma fallan, no se reporta como
        // error de guardado ni se cierra la app.
        val context = getApplication<Application>()
        val clientName = clients.value.firstOrNull { it.id == cid }?.fullName ?: "Cliente"
        val serviceNames = services.value.filter { it.id in selectedServiceIds.value }
            .joinToString(", ") { it.name }
        runCatching {
            NotificationHelper.showInfo(
                context,
                "Cita registrada",
                "$clientName · ${DateUtils.formatDateShort(dateText)} ${DateUtils.formatTime(startText)}",
                appointmentId = newId,
                type = "APPOINTMENT"
            )
            val settings = NotificationPrefs.settings(context).first()
            if (settings.enabled) {
                ReminderScheduler.schedule(
                    context, newId, clientName, serviceNames,
                    dateText, startText, settings.minutesBefore
                )
            }
        }
        error.value = null
        return true
    }
}
