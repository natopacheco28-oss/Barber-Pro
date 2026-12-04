package com.barberpro.app.ui.screens.appointments

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.AppointmentEntity
import com.barberpro.app.data.repository.AppointmentRepository
import com.barberpro.app.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@kotlinx.coroutines.ExperimentalCoroutinesApi
class AgendaViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = AppointmentRepository(container)

    private val _date = MutableStateFlow(DateUtils.today())
    val date: StateFlow<String> = _date

    val appointments: StateFlow<List<AppointmentEntity>> = _date.flatMapLatest { d -> repo.getByDate(d) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setDate(d: String) { _date.value = d }
}