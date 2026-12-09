package com.barberpro.app.ui.screens.quickattention

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.local.entities.CashMovementEntity
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BarberRepository
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.data.repository.CashRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.LoyaltyRepository
import com.barberpro.app.data.repository.SaleRepository
import com.barberpro.app.data.repository.ServiceRepository
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.NotificationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Flujo de atención rápida: cliente → servicio → barbero → cobro →
 * fidelidad → comprobante. Todo en una sola pantalla.
 */
class QuickAttentionViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val clientRepo = ClientRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val barberRepo = BarberRepository(container)
    private val saleRepo = SaleRepository(container)
    private val apptRepo = AppointmentRepository(container)
    private val cashRepo = CashRepository(container)
    private val loyaltyRepo = LoyaltyRepository(container)
    private val businessRepo = BusinessRepository(container)

    val clients: StateFlow<List<ClientEntity>> = clientRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val services: StateFlow<List<ServiceEntity>> = serviceRepo.getActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val barbers: StateFlow<List<BarberEntity>> = barberRepo.getActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchQuery = MutableStateFlow("")
    val selectedClientId = MutableStateFlow<Long?>(null)

    /** Cobro sin cliente registrado: público general o nombre escrito. */
    val walkIn = MutableStateFlow(false)
    val walkInName = MutableStateFlow("")

    /** Con cuánto pagó el cliente en efectivo; vacío = pago exacto. */
    val cashReceived = MutableStateFlow("")

    val selectedServiceIds = mutableStateOf<Set<Long>>(emptySet())
    val selectedBarberId = mutableStateOf<Long?>(null)
    val paymentMethod = mutableStateOf("Efectivo")
    val error = mutableStateOf<String?>(null)
    val processing = mutableStateOf(false)

    /** Resultado del cobro para el comprobante. */
    data class Receipt(
        val folio: String,
        val date: String,
        val time: String,
        val clientName: String,
        val serviceNames: String,
        val barberName: String,
        val total: Double,
        val method: String,
        val pointsEarned: Int,
        val cashReceived: Double,
        val change: Double
    )

    val receipt = mutableStateOf<Receipt?>(null)

    /**
     * Sugerencias de clientes: solo aparecen cuando la persona escribe algo y
     * todavía no eligió a nadie. Nunca se muestra la lista completa.
     */
    val filteredClients: StateFlow<List<ClientEntity>> =
        combine(searchQuery, clients, selectedClientId, walkIn) { q, list, selected, isWalkIn ->
            val term = q.trim()
            if (isWalkIn || selected != null || term.isBlank()) {
                emptyList()
            } else {
                list.asSequence()
                    .filter { it.fullName.contains(term, true) || it.phone.contains(term, true) }
                    .sortedBy {
                        when {
                            it.fullName.startsWith(term, true) -> 0
                            it.phone.startsWith(term) -> 1
                            else -> 2
                        }
                    }
                    .take(5)
                    .toList()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** El cliente cambió de nombre al editar: ya no está seleccionado. */
    fun onSearchChange(text: String) {
        searchQuery.value = text
        selectedClientId.value = null
        error.value = null
    }

    fun selectClient(client: ClientEntity) {
        selectedClientId.value = client.id
        searchQuery.value = client.fullName
        walkIn.value = false
        walkInName.value = ""
        error.value = null
    }

    fun setWalkIn(enabled: Boolean) {
        walkIn.value = enabled
        if (enabled) {
            selectedClientId.value = null
            searchQuery.value = ""
        } else {
            walkInName.value = ""
        }
        error.value = null
    }

    fun clearClient() {
        selectedClientId.value = null
        searchQuery.value = ""
        walkInName.value = ""
        error.value = null
    }

    /** Nombre con el que se registra un cobro sin cliente registrado. */
    val walkInLabel: String
        get() = walkInName.value.trim().ifBlank { "Cliente no registrado" }

    /** Monto recibido en efectivo (null si no se capturó). */
    val receivedAmount: Double?
        get() = cashReceived.value.trim().toDoubleOrNull()

    /** Cambio a devolver; 0 si no aplica o faltó capturar el monto. */
    val changeAmount: Double
        get() {
            val received = receivedAmount ?: return 0.0
            return (received - totalPrice).coerceAtLeast(0.0)
        }

    /** true si el monto capturado no alcanza para cubrir el total. */
    val receivedIsShort: Boolean
        get() = receivedAmount?.let { it < totalPrice } == true

    fun toggleService(id: Long) {
        val cur = selectedServiceIds.value.toMutableSet()
        if (!cur.add(id)) cur.remove(id)
        selectedServiceIds.value = cur
        error.value = null
    }

    fun selectBarber(id: Long) { selectedBarberId.value = id; error.value = null }

    val totalPrice: Double
        get() = services.value.filter { it.id in selectedServiceIds.value }.sumOf { it.price }

    private var defaultDuration: Int = 30

    init {
        viewModelScope.launch {
            businessRepo.get().firstOrNull()?.let { defaultDuration = it.defaultAppointmentDuration }
        }
    }

    val totalDuration: Int
        get() {
            val selected = services.value.filter { it.id in selectedServiceIds.value }
            if (selected.isEmpty()) return 0
            return selected.sumOf { if (it.durationMinutes > 0) it.durationMinutes else defaultDuration }
        }

    /**
     * Confirma la atención: registra la cita (finalizada), la venta,
     * visita/puntos de fidelidad y movimientos de caja si hay caja abierta.
     */
    fun confirm(onDone: () -> Unit) {
        if (processing.value) return
        val bid = selectedBarberId.value ?: run { error.value = "Selecciona un barbero"; return }
        if (selectedServiceIds.value.isEmpty()) { error.value = "Selecciona al menos un servicio"; return }
        val total = totalPrice
        if (total <= 0) { error.value = "El total debe ser mayor a 0"; return }

        // Cliente registrado O cobro sin registro (público general).
        val cid = selectedClientId.value
        if (cid == null && !walkIn.value) {
            error.value = "Elige un cliente de las sugerencias o activa “Cliente no registrado”"
            return
        }

        // Efectivo: se captura con cuánto pagó para calcular el cambio.
        val method = paymentMethod.value
        var received = total
        var change = 0.0
        if (method == "Efectivo" && cashReceived.value.isNotBlank()) {
            val r = cashReceived.value.trim().toDoubleOrNull()
            if (r == null || r < total) {
                error.value = "El monto recibido no alcanza para cubrir el total"
                return
            }
            received = r
            change = r - total
            if (change < 0.005) change = 0.0
        }

        processing.value = true
        viewModelScope.launch {
            try {
                val client = cid?.let { clientRepo.getById(it) }
                val serviceList = services.value.filter { it.id in selectedServiceIds.value }
                val barber = barberRepo.getById(bid)
                val duration = totalDuration
                val now = DateUtils.today()
                val start = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                val clientName = client?.fullName ?: walkInLabel

                // 1) Cita finalizada (registro de la visita). Sin cliente
                // registrado no se crea cita: la venta queda como público general.
                val apptId: Long? = if (cid != null) {
                    apptRepo.insert(
                        AppointmentEntity(
                            clientId = cid,
                            barberId = bid,
                            serviceIds = selectedServiceIds.value.joinToString(","),
                            date = now,
                            startTime = start,
                            endTime = DateUtils.addMinutes(start, duration),
                            durationMinutes = duration,
                            price = total,
                            status = "FINISHED",
                            observations = "Atención rápida"
                        )
                    )
                } else null

                // 2) Fidelidad: visita + puntos (una sola vez, aquí)
                var pointsEarned = 0
                val business = businessRepo.get().firstOrNull()
                if (business?.loyaltyEnabled == true && client != null) {
                    val rule = loyaltyRepo.getActiveRule().firstOrNull()
                    if (rule != null) {
                        pointsEarned = rule.pointsPerVisit + (total * rule.pointsPerPeso).toInt()
                        clientRepo.update(
                            client.copy(
                                visits = client.visits + 1,
                                totalSpent = client.totalSpent + total,
                                points = client.points + pointsEarned
                            )
                        )
                    }
                }

                // 3) Venta. Folio corto y consecutivo: la fecha y la hora
                // se imprimen por separado en el comprobante.
                val folio = saleRepo.nextFolio()
                val items = serviceList.joinToString(", ") { it.name }
                saleRepo.insert(
                    SaleEntity(
                        appointmentId = apptId,
                        clientId = cid,
                        barberId = bid,
                        items = items,
                        subtotal = total,
                        total = total,
                        paymentMethods = "${method}:$total",
                        pointsEarned = pointsEarned,
                        folio = folio
                    )
                )

                // 4) Caja abierta: movimiento
                try {
                    val openReg = cashRepo.getOpen().first()
                    if (openReg != null) {
                        cashRepo.addMovement(
                            CashMovementEntity(
                                registerId = openReg.id,
                                type = "SALE",
                                amount = total,
                                description = "$items · $folio"
                            )
                        )
                    }
                } catch (_: Exception) { }

                NotificationHelper.log(
                    getApplication<Application>(), "APPOINTMENT",
                    "Atención rápida: $clientName",
                    "$items · ${com.barberpro.app.util.CurrencyFmt.format(total)}",
                    appointmentId = apptId, clientId = cid
                )

                receipt.value = Receipt(
                    folio = folio,
                    date = now,
                    time = start,
                    clientName = clientName,
                    serviceNames = items,
                    barberName = barber?.name ?: "",
                    total = total,
                    method = method,
                    pointsEarned = pointsEarned,
                    cashReceived = received,
                    change = change
                )
                error.value = null
                onDone()
            } catch (e: Exception) {
                error.value = "Error al registrar: ${e.message}"
            } finally {
                processing.value = false
            }
        }
    }

    /** Reinicia el flujo para una nueva atención. */
    fun reset() {
        selectedClientId.value = null
        selectedServiceIds.value = emptySet()
        selectedBarberId.value = null
        searchQuery.value = ""
        walkIn.value = false
        walkInName.value = ""
        cashReceived.value = ""
        paymentMethod.value = "Efectivo"
        receipt.value = null
        error.value = null
    }
}
