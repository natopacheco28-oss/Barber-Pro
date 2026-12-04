package com.barberpro.app.ui.screens.appointments

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = AppointmentRepository(container)

    private val _date = MutableStateFlow(DateUtils.today())
    val date: StateFlow<String> = _date

    val appointments: StateFlow<List<AppointmentEntity>> = _date.flatMapLatest { d -> repo.getByDate(d) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Cita por fecha para la vista semanal (7 días desde la fecha seleccionada). */
    data class DayCount(val date: String, val count: Int, val pending: Int)

    val weekDays: StateFlow<List<DayCount>> = _date.flatMapLatest { start ->
        val dates = (0..6).map { DateUtils.shiftDate(start, it) }
        combine(dates.map { d -> repo.countByDate(d) }) { counts ->
            dates.mapIndexed { i, d -> DayCount(d, counts[i], 0) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Cuentas por día del mes visible (vista mensual). */
    val monthDays: StateFlow<List<DayCount>> = _date.flatMapLatest { anchor ->
        val prefix = anchor.substring(0, 7) // yyyy-MM
        val daysInMonth = try {
            java.time.LocalDate.parse(anchor).lengthOfMonth()
        } catch (e: Exception) { 31 }
        val dates = (1..daysInMonth).map { String.format("%s-%02d", prefix, it) }
        combine(dates.map { d -> repo.countByDate(d) }) { counts ->
            dates.mapIndexed { i, d -> DayCount(d, counts[i], 0) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setDate(d: String) { _date.value = d }

    fun goToToday() { _date.value = DateUtils.today() }
}
