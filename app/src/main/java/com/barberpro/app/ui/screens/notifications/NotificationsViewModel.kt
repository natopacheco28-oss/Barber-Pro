package com.barberpro.app.ui.screens.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.WhatsAppLogEntity
import com.barberpro.app.data.repository.WhatsAppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NotificationsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = WhatsAppRepository(container)
    val logs: StateFlow<List<WhatsAppLogEntity>> = repo.getLogs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun markSent(log: WhatsAppLogEntity) {
        viewModelScope.launch {
            repo.update(log.copy(status = "SENT", confirmedAt = System.currentTimeMillis()))
        }
    }
}