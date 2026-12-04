package com.barberpro.app.ui.screens.barbers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.BarberEntity
import com.barberpro.app.data.repository.BarberRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BarbersViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = BarberRepository(container)
    val barbers: StateFlow<List<BarberEntity>> = repo.getAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, phone: String) {
        viewModelScope.launch { repo.insert(BarberEntity(name = name, phone = phone)) }
    }
    fun delete(b: BarberEntity) {
        viewModelScope.launch { repo.delete(b) }
    }
}