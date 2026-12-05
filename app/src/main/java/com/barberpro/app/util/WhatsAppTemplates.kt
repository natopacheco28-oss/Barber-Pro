package com.barberpro.app.util

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.waDataStore by preferencesDataStore(name = "whatsapp_templates")

/**
 * Plantillas de mensajes WhatsApp con variables {cliente}, {negocio}, etc.
 * Se guardan en DataStore para sobrevivir al cierre de la aplicación.
 */
object WhatsAppTemplates {

    const val VAR_CLIENTE = "{cliente}"
    const val VAR_NEGOCIO = "{negocio}"
    const val VAR_FECHA = "{fecha}"
    const val VAR_HORA = "{hora}"
    const val VAR_SERVICIO = "{servicio}"
    const val VAR_BARBERO = "{barbero}"
    const val VAR_PRECIO = "{precio}"
    const val VAR_TELEFONO = "{telefono}"

    val VARIABLES = listOf(
        VAR_CLIENTE, VAR_NEGOCIO, VAR_FECHA, VAR_HORA,
        VAR_SERVICIO, VAR_BARBERO, VAR_PRECIO, VAR_TELEFONO
    )

    val DEFAULT_CONFIRMATION =
        "¡Hola, $VAR_CLIENTE! Tu cita en $VAR_NEGOCIO ha quedado agendada correctamente. 💈\n" +
            "\n📅 Fecha: $VAR_FECHA\n" +
            "🕒 Hora: $VAR_HORA\n" +
            "✂️ Servicio: $VAR_SERVICIO\n" +
            "💈 Barbero: $VAR_BARBERO\n" +
            "\n¡Gracias por tu preferencia!"

    val DEFAULT_REMINDER =
        "¡Hola, $VAR_CLIENTE! 👋 Te recordamos que tienes una cita en $VAR_NEGOCIO el día $VAR_FECHA a las $VAR_HORA.\n" +
            "\nServicio: $VAR_SERVICIO\n" +
            "Barbero: $VAR_BARBERO\n" +
            "\n¡Te esperamos! Gracias por confiar en nosotros. 💈"

    private val KEY_CONFIRMATION = stringPreferencesKey("template_confirmation")
    private val KEY_REMINDER = stringPreferencesKey("template_reminder")

    data class Templates(val confirmation: String, val reminder: String)

    fun templates(context: Context): Flow<Templates> =
        context.waDataStore.data.map { p ->
            Templates(
                confirmation = p[KEY_CONFIRMATION] ?: DEFAULT_CONFIRMATION,
                reminder = p[KEY_REMINDER] ?: DEFAULT_REMINDER
            )
        }

    suspend fun saveConfirmation(context: Context, text: String) {
        context.waDataStore.edit { it[KEY_CONFIRMATION] = text.ifBlank { DEFAULT_CONFIRMATION } }
    }

    suspend fun saveReminder(context: Context, text: String) {
        context.waDataStore.edit { it[KEY_REMINDER] = text.ifBlank { DEFAULT_REMINDER } }
    }

    suspend fun restoreDefaults(context: Context) {
        context.waDataStore.edit {
            it[KEY_CONFIRMATION] = DEFAULT_CONFIRMATION
            it[KEY_REMINDER] = DEFAULT_REMINDER
        }
    }

    /**
     * Sustituye las variables de la plantilla. Un valor vacío no deja el
     * literal de la variable: se limpia la línea sobrante de forma discreta.
     */
    fun render(template: String, values: Map<String, String>): String {
        var out = template
        values.forEach { (key, raw) ->
            val value = raw.trim()
            out = out.replace(key, value)
        }
        // Limpieza: líneas que quedaron solo con etiquetas sin dato ("Servicio: ")
        out = out.lines()
            .filterNot { line ->
                val t = line.trim()
                t.isNotEmpty() && t.endsWith(":") &&
                    t.substringBefore(':').length <= 12 &&
                    !t.contains(Regex("\\S+\\s+\\S"))
            }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
        return out.trim()
    }
}
