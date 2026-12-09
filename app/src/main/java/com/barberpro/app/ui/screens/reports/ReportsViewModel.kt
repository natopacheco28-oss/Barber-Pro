package com.barberpro.app.ui.screens.reports

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.data.repository.BarberRepository
import com.barberpro.app.data.repository.SaleRepository
import com.barberpro.app.data.repository.ServiceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Períodos del selector de reportes.
 */
enum class ReportPeriod(val label: String) {
    TODAY("Hoy"),
    LAST_7("Últimos 7 días"),
    LAST_30("Últimos 30 días"),
    THIS_MONTH("Este mes"),
    PREV_MONTH("Mes anterior")
}

class ReportsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val saleRepo = SaleRepository(container)
    private val apptRepo = AppointmentRepository(container)
    private val serviceRepo = ServiceRepository(container)
    private val barberRepo = BarberRepository(container)

    private val _period = MutableStateFlow(ReportPeriod.LAST_7)
    val period: StateFlow<ReportPeriod> = _period

    // ── Rangos de fecha del período ──
    private fun rangeFor(p: ReportPeriod): Pair<LocalDate, LocalDate> {
        val today = LocalDate.now()
        return when (p) {
            ReportPeriod.TODAY -> today to today
            ReportPeriod.LAST_7 -> today.minusDays(6) to today
            ReportPeriod.LAST_30 -> today.minusDays(29) to today
            ReportPeriod.THIS_MONTH -> today.withDayOfMonth(1) to today
            ReportPeriod.PREV_MONTH -> {
                val first = today.withDayOfMonth(1).minusMonths(1)
                first to first.withDayOfMonth(first.lengthOfMonth())
            }
        }
    }

    private fun epochOf(d: LocalDate, endOfDay: Boolean): Long {
        val dt = if (endOfDay) d.plusDays(1).atStartOfDay() else d.atStartOfDay()
        return dt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - if (endOfDay) 1 else 0
    }

    // ── Flujos de datos del período ──
    private val _sales = MutableStateFlow<List<SaleEntity>>(emptyList())
    private val _appointments = MutableStateFlow<List<AppointmentEntity>>(emptyList())
    private val _services = MutableStateFlow<List<ServiceEntity>>(emptyList())
    private val _barbers = MutableStateFlow<List<BarberEntity>>(emptyList())

    /** Exponidos para que la UI se recomponga al cargar datos. */
    val sales: StateFlow<List<SaleEntity>> = _sales
    val appointments: StateFlow<List<AppointmentEntity>> = _appointments
    val services: StateFlow<List<ServiceEntity>> = _services
    val barbers: StateFlow<List<BarberEntity>> = _barbers

    // IMPORTANTE: estos flujos se declaran ANTES del bloque init.
    // El init los usa de inmediato (viewModelScope corre en Main.immediate);
    // si se declararan después, valdrían null y la app se cerraba al abrir Reportes.
    val todayTotal = MutableStateFlow(0.0)
    val weekTotal = MutableStateFlow(0.0)
    val monthTotal = MutableStateFlow(0.0)

    /** Error legible para la UI; un fallo de datos no debe cerrar la app. */
    val error = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            runCatching {
                serviceRepo.getAll().collect { _services.value = it }
            }.onFailure { error.value = "No se pudieron cargar los servicios" }
        }
        viewModelScope.launch {
            runCatching {
                barberRepo.getAll().collect { _barbers.value = it }
            }.onFailure { error.value = "No se pudieron cargar los barberos" }
        }
        viewModelScope.launch {
            // Totales fijos: hoy / semana / mes corriente
            runCatching {
                val today = LocalDate.now()
                todayTotal.value = saleRepo.totalByRange(epochOf(today, false), System.currentTimeMillis())
                weekTotal.value = saleRepo.totalByRange(epochOf(today.minusDays(6), false), System.currentTimeMillis())
                monthTotal.value = saleRepo.totalByRange(epochOf(today.withDayOfMonth(1), false), System.currentTimeMillis())
            }.onFailure { error.value = "No se pudieron calcular los totales" }
        }
        // Recarga al cambiar de período
        viewModelScope.launch {
            _period.collect { p -> loadPeriod(p) }
        }
    }

    private suspend fun loadPeriod(p: ReportPeriod) {
        runCatching {
            val (from, to) = rangeFor(p)
            _sales.value = saleRepo.getByRange(epochOf(from, false), epochOf(to, true)).first()
            _appointments.value = apptRepo.getByDateRange(from.toString(), to.toString()).first()
            error.value = null
        }.onFailure { e ->
            _sales.value = emptyList()
            _appointments.value = emptyList()
            error.value = "No se pudieron cargar los reportes: ${e.message ?: "error desconocido"}"
        }
    }

    fun setPeriod(p: ReportPeriod) {
        _period.value = p
    }

    // ── Indicadores derivados del período (recalculados desde los flows) ──
    fun income(sales: List<SaleEntity>): Double = sales.sumOf { it.total }
    fun avgTicket(sales: List<SaleEntity>): Double =
        if (sales.isEmpty()) 0.0 else sales.sumOf { it.total } / sales.size
    fun clientsServed(sales: List<SaleEntity>, appts: List<AppointmentEntity>): Int =
        (sales.mapNotNull { it.clientId } + appts.map { it.clientId }).distinct().size
    fun servicesPerformed(appts: List<AppointmentEntity>): Int = appts.sumOf {
        it.serviceIds.split(",").count { s -> s.trim().isNotBlank() }
    }

    // ── Datos para gráficas ──

    /** Ingresos por día del período. */
    fun incomeByDay(): List<Pair<String, Double>> {
        val (from, to) = rangeFor(_period.value)
        val days = mutableListOf<LocalDate>()
        var d = from
        while (!d.isAfter(to)) { days.add(d); d = d.plusDays(1) }
        if (days.size > 31) {
            // Si el rango es muy largo, agrupa por semana
            return incomeByBucket(days)
        }
        val byDate = _sales.value.groupBy { s ->
            java.time.Instant.ofEpochMilli(s.createdAt)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        }
        return days.map { day ->
            val label = if (days.size <= 7)
                day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("es", "MX"))
            else day.dayOfMonth.toString()
            label to (byDate[day]?.sumOf { it.total } ?: 0.0)
        }
    }

    private fun incomeByBucket(days: List<LocalDate>): List<Pair<String, Double>> {
        val byDate = _sales.value.groupBy { s ->
            java.time.Instant.ofEpochMilli(s.createdAt)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        }
        return days.chunked(7).mapIndexed { i, week ->
            val total = week.sumOf { byDate[it]?.sumOf { s -> s.total } ?: 0.0 }
            "S${i + 1}" to total
        }
    }

    /** Servicios más vendidos (por número de citas que los incluyen). */
    fun topServices(): List<Pair<String, Double>> {
        val counts = mutableMapOf<String, Int>()
        _appointments.value.forEach { a ->
            if (a.status == "CANCELED") return@forEach
            a.serviceIds.split(",").mapNotNull { it.trim().toLongOrNull() }.forEach { id ->
                val name = _services.value.firstOrNull { it.id == id }?.name ?: return@forEach
                counts[name] = (counts[name] ?: 0) + 1
            }
        }
        return counts.entries.sortedByDescending { it.value }.take(6)
            .map { it.key to it.value.toDouble() }
    }

    /** Rendimiento por barbero (ingresos de citas finalizadas). */
    fun barberPerformance(): List<Pair<String, Double>> {
        val byBarber = mutableMapOf<Long, Double>()
        _appointments.value.filter { it.status == "FINISHED" }.forEach { a ->
            byBarber[a.barberId] = (byBarber[a.barberId] ?: 0.0) + (a.price - a.discount)
        }
        return byBarber.entries.map { (id, total) ->
            (_barbers.value.firstOrNull { it.id == id }?.name ?: "Barbero") to total
        }.sortedByDescending { it.second }.take(6)
    }

    /** Citas por estado (para gráfica circular). */
    fun appointmentsByStatus(): List<Pair<String, Double>> {
        val labels = mapOf(
            "PENDING" to "Pendientes",
            "CONFIRMED" to "Confirmadas",
            "IN_PROGRESS" to "En curso",
            "FINISHED" to "Finalizadas",
            "CANCELED" to "Canceladas",
            "NO_SHOW" to "No asistió"
        )
        return _appointments.value.groupingBy { it.status }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { (status, count) -> (labels[status] ?: status) to count.toDouble() }
    }
}
