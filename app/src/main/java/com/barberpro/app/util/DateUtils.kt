package com.barberpro.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {

    /**
     * Lee una hora escrita por el usuario y la convierte a minutos desde
     * medianoche. Acepta "09:30", "9:30", "0930", "9", "9am", "09:00 pm",
     * "2:00 p.m.".
     *
     * Devuelve null si el texto no es una hora válida. Nunca lanza excepción.
     */
    fun parseTime(time: String): Int? {
        var text = time.trim().lowercase(Locale.ROOT)
        if (text.isBlank()) return null
        // Quita "a. m.", "p. m.", "am", "pm" y lo recuerda.
        val hasAm = Regex("a\\.?\\s*m\\.?$").containsMatchIn(text)
        val hasPm = Regex("p\\.?\\s*m\\.?$").containsMatchIn(text)
        text = text
            .replace(Regex("a\\.?\\s*m\\.?$"), "")
            .replace(Regex("p\\.?\\s*m\\.?$"), "")
            .trim()
        val parts = text.split(":", ".", " ", "-").filter { it.isNotBlank() }
        if (parts.isEmpty() || parts.size > 2) return null
        var hour = parts[0].toIntOrNull() ?: return null
        val minute = if (parts.size == 2) (parts[1].toIntOrNull() ?: return null) else 0
        if (hasAm || hasPm) {
            if (hour !in 1..12) return null
            hour = when {
                hasAm && hour == 12 -> 0
                hasPm && hour != 12 -> hour + 12
                else -> hour
            }
        }
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    /** true si el texto es una hora válida (formato 24 h o con am/pm). */
    fun isValidTime(time: String): Boolean = parseTime(time) != null

    /** Devuelve la hora en formato HH:mm, o null si no es válida. */
    fun normalizeTime(time: String): String? = parseTime(time)?.let { minutesToTime(it) }

    /** true si el texto es una fecha válida yyyy-MM-dd. */
    fun isValidDate(date: String): Boolean = try {
        LocalDate.parse(date.trim())
        true
    } catch (e: Exception) {
        false
    }

    fun today(): String = LocalDate.now().toString()

    fun formatDate(date: String): String {
        return try {
            val d = LocalDate.parse(date)
            val fmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM, yyyy", Locale("es", "MX"))
            d.format(fmt)
        } catch (e: Exception) { date }
    }

    /** Hora en formato 12 h, por ejemplo "6:05 PM". Si no es válida, devuelve el texto. */
    fun formatTime(time: String): String {
        val mins = parseTime(time) ?: return time
        val h24 = mins / 60
        val m = mins % 60
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val suffix = if (h24 < 12) "AM" else "PM"
        return String.format("%d:%02d %s", h12, m, suffix)
    }

    /** Fecha corta dd/MM/yyyy para tickets. */
    fun formatDateShort(date: String): String = try {
        LocalDate.parse(date).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    } catch (e: Exception) { date }

    /** Fecha y hora de una cita en una sola línea: "dd/MM/yyyy · h:mm AM/PM". */
    fun formatDateTime(date: String, time: String): String =
        "${formatDateShort(date)} · ${formatTime(time)}"

    /** Fecha y hora de un instante (ventas, notificaciones) siempre en formato 12 h. */
    fun formatTimestamp(timestamp: Long): String = try {
        val dt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        val h24 = dt.hour
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val suffix = if (h24 < 12) "AM" else "PM"
        String.format(
            Locale.US,
            "%02d/%02d/%04d %d:%02d %s",
            dt.dayOfMonth, dt.monthValue, dt.year, h12, dt.minute, suffix
        )
    } catch (e: Exception) { "" }

    /**
     * Folio corto y legible, independiente de la fecha.
     * Ejemplo: folio("V", 12) = "V-00012".
     */
    fun folio(prefix: String, sequence: Int): String =
        "$prefix-" + sequence.coerceAtLeast(1).toString().padStart(5, '0')

    /**
     * Suma minutos a una hora. Si la hora no es válida, devuelve el texto
     * original en lugar de cerrar la app.
     */
    fun addMinutes(time: String, minutes: Int): String {
        val base = parseTime(time) ?: return time
        return minutesToTime(base + minutes)
    }

    /** Minutos desde medianoche. Devuelve 0 si el texto no es una hora válida. */
    fun timeToMinutes(time: String): Int = parseTime(time) ?: 0

    fun minutesToTime(mins: Int): String {
        val total = ((mins % 1440) + 1440) % 1440
        val h = total / 60
        val m = total % 60
        return String.format("%02d:%02d", h, m)
    }

    fun shiftDate(date: String, days: Int): String {
        return try { LocalDate.parse(date).plusDays(days.toLong()).toString() } catch (e: Exception) { date }
    }

    fun nowMillis(): Long = System.currentTimeMillis()
}
