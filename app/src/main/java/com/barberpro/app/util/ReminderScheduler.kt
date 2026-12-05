package com.barberpro.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.barberpro.app.worker.AlarmReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ReminderScheduler {

    /** Convierte "yyyy-MM-dd" + "HH:mm" a milisegundos epoch. */
    fun dateTimeToMillis(date: String, time: String): Long? = try {
        LocalDateTime.of(LocalDate.parse(date), java.time.LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    } catch (e: Exception) {
        null
    }

    /**
     * Programa/repograma el recordatorio de una cita. El requestCode es el
     * id de la cita: reprogramar reemplaza la alarma anterior (sin duplicados).
     */
    fun schedule(
        context: Context,
        appointmentId: Long,
        clientName: String,
        service: String,
        date: String,
        time: String,
        minutesBefore: Int
    ) {
        val triggerAt = dateTimeToMillis(date, time)?.minus(minutesBefore * 60_000L) ?: return
        if (triggerAt <= System.currentTimeMillis()) return // ya pasó: no programar
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("appointmentId", appointmentId)
            putExtra("clientName", clientName)
            putExtra("service", service)
            putExtra("time", time)
            putExtra("date", date)
        }
        val pi = PendingIntent.getBroadcast(
            context, appointmentId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (e: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    /** Cancela el recordatorio pendiente de una cita (al cancelarla). */
    fun cancel(context: Context, appointmentId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, appointmentId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
        pi.cancel()
    }
}
