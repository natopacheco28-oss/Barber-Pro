package com.barberpro.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    fun today(): String = LocalDate.now().toString()

    fun formatDate(date: String): String {
        return try {
            val d = LocalDate.parse(date)
            val fmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM, yyyy", Locale("es", "MX"))
            d.format(fmt)
        } catch (e: Exception) { date }
    }

    fun formatTime(time: String): String = time

    fun addMinutes(time: String, minutes: Int): String {
        val parts = time.split(":")
        val h = parts[0].toInt()
        val m = parts[1].toInt()
        val total = h * 60 + m + minutes
        val nh = (total / 60) % 24
        val nm = total % 60
        return String.format("%02d:%02d", nh, nm)
    }

    fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    fun minutesToTime(mins: Int): String {
        val h = (mins / 60) % 24
        val m = mins % 60
        return String.format("%02d:%02d", h, m)
    }

    fun shiftDate(date: String, days: Int): String {
        return try { LocalDate.parse(date).plusDays(days.toLong()).toString() } catch (e: Exception) { date }
    }

    fun nowMillis(): Long = System.currentTimeMillis()
}