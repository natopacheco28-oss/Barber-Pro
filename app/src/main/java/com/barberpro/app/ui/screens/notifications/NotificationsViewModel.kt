package com.barberpro.app.ui.screens.notifications

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.data.local.entities.NotificationEntity
import com.barberpro.app.data.local.entities.WhatsAppLogEntity
import com.barberpro.app.data.repository.NotificationRepository
import com.barberpro.app.data.repository.WhatsAppRepository
import com.barberpro.app.util.NotificationPrefs
import com.barberpro.app.util.ReminderSettings
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NotificationsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as com.barberpro.app.BarberProApp).container
    private val repo = NotificationRepository(container)
    private val waRepo = WhatsAppRepository(container)
    private val context = getApplication<Application>()

    /** Filtro activo: ALL, APPOINTMENT, REMINDER, WHATSAPP, SYSTEM */
    private val _filter = MutableStateFlow("ALL")
    val filter: StateFlow<String> = _filter

    val items: StateFlow<List<NotificationEntity>> = repo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = repo.unreadCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Logs de WhatsApp (categoría aparte con acción de confirmar envío). */
    val waLogs: StateFlow<List<WhatsAppLogEntity>> = waRepo.getLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Registros filtrados por categoría. */
    val filtered: StateFlow<List<NotificationEntity>> = _filter
        .combine(items) { f, list ->
            if (f == "ALL") list else list.filter { it.type == f }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Configuración de recordatorios ──
    val reminderSettings = mutableStateOf(ReminderSettings())
    val settingsLoaded = mutableStateOf(false)

    init {
        viewModelScope.launch {
            NotificationPrefs.settings(context).collect {
                reminderSettings.value = it
                settingsLoaded.value = true
            }
        }
    }

    fun setEnabled(enabled: Boolean) = saveSettings(reminderSettings.value.copy(enabled = enabled))

    fun setMinutes(minutes: Int) = saveSettings(reminderSettings.value.copy(minutesBefore = minutes))

    private fun saveSettings(s: ReminderSettings) {
        reminderSettings.value = s
        viewModelScope.launch { NotificationPrefs.save(context, s) }
    }

    fun markRead(item: NotificationEntity) {
        if (item.read) return
        viewModelScope.launch { repo.markRead(item.id) }
    }

    fun markAllRead() {
        viewModelScope.launch { repo.markAllRead() }
    }

    fun markWaSent(log: WhatsAppLogEntity) {
        viewModelScope.launch { waRepo.markSent(log.id) }
    }

    fun setFilter(f: String) { _filter.value = f }
}
