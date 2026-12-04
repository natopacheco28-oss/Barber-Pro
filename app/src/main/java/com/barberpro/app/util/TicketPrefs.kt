package com.barberpro.app.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ticketDataStore by preferencesDataStore(name = "ticket_prefs")

/** Opciones de personalización de tickets impresos. */
data class TicketOptions(
    val showLogo: Boolean = true,
    val showTax: Boolean = true,
    val paperWidthMm: Int = 80,      // 58 o 80
    val footer: String = "¡Gracias por su visita!",
    val headerNote: String = ""
)

object TicketPrefs {
    private val KEY_SHOW_LOGO = booleanPreferencesKey("show_logo")
    private val KEY_SHOW_TAX = booleanPreferencesKey("show_tax")
    private val KEY_PAPER = intPreferencesKey("paper_width_mm")
    private val KEY_FOOTER = stringPreferencesKey("footer")
    private val KEY_HEADER = stringPreferencesKey("header_note")

    fun options(context: Context): Flow<TicketOptions> =
        context.ticketDataStore.data.map { p ->
            TicketOptions(
                showLogo = p[KEY_SHOW_LOGO] ?: true,
                showTax = p[KEY_SHOW_TAX] ?: true,
                paperWidthMm = p[KEY_PAPER] ?: 80,
                footer = p[KEY_FOOTER] ?: "¡Gracias por su visita!",
                headerNote = p[KEY_HEADER] ?: ""
            )
        }

    suspend fun save(context: Context, o: TicketOptions) {
        context.ticketDataStore.edit { p ->
            p[KEY_SHOW_LOGO] = o.showLogo
            p[KEY_SHOW_TAX] = o.showTax
            p[KEY_PAPER] = o.paperWidthMm
            p[KEY_FOOTER] = o.footer
            p[KEY_HEADER] = o.headerNote
        }
    }
}
