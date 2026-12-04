package com.barberpro.app.ui.screens.services

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.ServiceEntity
import com.barberpro.app.data.repository.ServiceRepository
import kotlinx.coroutines.flow.*

class ServicesViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = ServiceRepository(container)
    val services: StateFlow<List<ServiceEntity>> = repo.getAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}