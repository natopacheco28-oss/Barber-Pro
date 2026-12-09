package com.barberpro.app.ui.screens.commissions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.local.entities.ClientEntity
import com.barberpro.app.data.local.entities.SaleEntity
import com.barberpro.app.data.repository.BarberRepository
import com.barberpro.app.data.repository.ClientRepository
import com.barberpro.app.data.repository.SaleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

enum class CommissionPeriod(val label: String) {
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("Este mes")
}

enum class RankingMode(val label: String) {
    CUTS("Cortes"),
    REVENUE("Ingresos"),
    COMMISSION("Comisión")
}

/** Fila del historial de cortes/ventas por barbero. */
data class CommissionRow(
    val saleId: Long,
    val dateTime: String,
    val clientName: String,
    val items: String,
    val barberName: String,
    val total: Double,
    val commission: Double
)

/** Resumen agregado por barbero para el periodo seleccionado. */
data class BarberSummary(
    val barberId: Long?,
    val name: String,
    val cuts: Int,
    val revenue: Double,
    val commission: Double
)

class CommissionsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val saleRepo = SaleRepository(container)
    private val barberRepo = BarberRepository(container)
    private val clientRepo = ClientRepository(container)

    val barbers: StateFlow<List<BarberEntity>> = barberRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val clients = MutableStateFlow<List<ClientEntity>>(emptyList())

    private val _period = MutableStateFlow(CommissionPeriod.TODAY)
    val period: StateFlow<CommissionPeriod> = _period

    private val _barberId = MutableStateFlow<Long?>(null) // null = todos
    val barberId: StateFlow<Long?> = _barberId

    private val _mode = MutableStateFlow(RankingMode.CUTS)
    val mode: StateFlow<RankingMode> = _mode

    private val _sales = MutableStateFlow<List<SaleEntity>>(emptyList())
    val sales: StateFlow<List<SaleEntity>> = _sales

    private val _todaySales = MutableStateFlow<List<SaleEntity>>(emptyList())
    val todaySales: StateFlow<List<SaleEntity>> = _todaySales

    private val dtFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a", Locale("es", "MX"))

    init {
        viewModelScope.launch { clientRepo.getAll().collect { clients.value = it } }
        viewModelScope.launch { _period.collect { load() } }
        viewModelScope.launch { refreshToday() }
    }

    fun setPeriod(p: CommissionPeriod) { _period.value = p }
    fun setBarber(id: Long?) { _barberId.value = id }
    fun setMode(m: RankingMode) { _mode.value = m }

    private fun rangeOf(p: CommissionPeriod): Pair<Long, Long> {
        val today = LocalDate.now()
        val from = when (p) {
            CommissionPeriod.TODAY -> today
            CommissionPeriod.WEEK -> today.minusDays(6)
            CommissionPeriod.MONTH -> today.withDayOfMonth(1)
        }
        val zone = ZoneId.systemDefault()
        val fromMs = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val toMs = System.currentTimeMillis()
        return fromMs to toMs
    }

    private suspend fun load() {
        val (from, to) = rangeOf(_period.value)
        _sales.value = saleRepo.getByRange(from, to).first()
        refreshToday()
    }

    private suspend fun refreshToday() {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val fromMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
        _todaySales.value = saleRepo.getByRange(fromMs, System.currentTimeMillis()).first()
    }

    // ── Comisiones ─────────────────────────────────────────────
    fun commissionFor(barber: BarberEntity?, saleTotal: Double): Double {
        if (barber == null || barber.commissionValue <= 0.0) return 0.0
        return when (barber.commissionType) {
            "FIXED" -> barber.commissionValue
            else -> saleTotal * (barber.commissionValue / 100.0)
        }
    }

    private fun barberFor(id: Long?): BarberEntity? = barbers.value.firstOrNull { it.id == id }

    private fun salesInScope(): List<SaleEntity> =
        if (_barberId.value == null) _sales.value
        else _sales.value.filter { it.barberId == _barberId.value }

    /** Resumen por barbero para el periodo (respeta el filtro de empleado). */
    fun summary(): List<BarberSummary> {
        val grouped = salesInScope().groupBy { it.barberId }
        return grouped.map { (id, list) ->
            val b = barberFor(id)
            BarberSummary(
                barberId = id,
                name = b?.name ?: "Sin asignar",
                cuts = list.size,
                revenue = list.sumOf { it.total },
                commission = list.sumOf { commissionFor(b, it.total) }
            )
        }.sortedWith(
            when (_mode.value) {
                RankingMode.CUTS -> compareByDescending<BarberSummary> { it.cuts }
                RankingMode.REVENUE -> compareByDescending { it.revenue }
                RankingMode.COMMISSION -> compareByDescending { it.commission }
            }
        )
    }

    /** Datos para la gráfica de ranking según el modo elegido. */
    fun rankingChart(): List<Pair<String, Double>> =
        summary().take(8).map {
            it.name to when (_mode.value) {
                RankingMode.CUTS -> it.cuts.toDouble()
                RankingMode.REVENUE -> it.revenue
                RankingMode.COMMISSION -> it.commission
            }
        }

    /** Historial detallado: cliente, servicios, fecha/hora, precio y comisión. */
    fun history(): List<CommissionRow> {
        val clientNames = clients.value.associate { it.id to it.fullName }
        return salesInScope()
            .sortedByDescending { it.createdAt }
            .map { s ->
                val b = barberFor(s.barberId)
                CommissionRow(
                    saleId = s.id,
                    dateTime = Instant.ofEpochMilli(s.createdAt).atZone(ZoneId.systemDefault()).format(dtFormatter),
                    clientName = s.clientId?.let { clientNames[it] } ?: "Cliente general",
                    items = s.items,
                    barberName = b?.name ?: "Sin asignar",
                    total = s.total,
                    commission = commissionFor(b, s.total)
                )
            }
    }

    /** Cierre diario: totales de hoy (independiente del filtro de periodo). */
    data class DayClose(
        val cuts: Int,
        val revenue: Double,
        val commission: Double,
        val perBarber: List<BarberSummary>
    )

    fun todayClose(): DayClose {
        val grouped = _todaySales.value.groupBy { it.barberId }
        val perBarber = grouped.map { (id, list) ->
            val b = barberFor(id)
            BarberSummary(
                barberId = id,
                name = b?.name ?: "Sin asignar",
                cuts = list.size,
                revenue = list.sumOf { it.total },
                commission = list.sumOf { commissionFor(b, it.total) }
            )
        }.sortedByDescending { it.commission }
        return DayClose(
            cuts = _todaySales.value.size,
            revenue = _todaySales.value.sumOf { it.total },
            commission = perBarber.sumOf { it.commission },
            perBarber = perBarber
        )
    }
}
