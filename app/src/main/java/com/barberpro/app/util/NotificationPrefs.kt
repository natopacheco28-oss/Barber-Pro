package com.barberpro.app.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notifDataStore by preferencesDataStore(name = "notification_prefs")

/** Configuración de recordatorios locales de citas. */
data class ReminderSettings(
    val enabled: Boolean = true,
    /** Minutos antes de la cita para avisar. Predeterminado: 20. */
    val minutesBefore: Int = 20
)

object NotificationPrefs {
    private val KEY_ENABLED = booleanPreferencesKey("reminders_enabled")
    private val KEY_MINUTES = intPreferencesKey("reminders_minutes_before")

    val PRESET_MINUTES = listOf(60, 30, 20, 10)

    fun settings(context: Context): Flow<ReminderSettings> =
        context.notifDataStore.data.map { p ->
            ReminderSettings(
                enabled = p[KEY_ENABLED] ?: true,
                minutesBefore = p[KEY_MINUTES] ?: 20
            )
        }

    suspend fun save(context: Context, s: ReminderSettings) {
        context.notifDataStore.edit { p ->
            p[KEY_ENABLED] = s.enabled
            p[KEY_MINUTES] = s.minutesBefore.coerceAtLeast(1)
        }
    }
}
