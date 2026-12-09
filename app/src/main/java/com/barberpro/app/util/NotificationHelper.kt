package com.barberpro.app.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.barberpro.app.BarberProApp
import com.barberpro.app.MainActivity
import com.barberpro.app.data.local.entities.NotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object NotificationHelper {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Registra una notificación en el centro de notificaciones (historial).
     * Usa el contenedor de la app; tolera errores para no romper el flujo.
     */
    fun log(
        context: Context,
        type: String,
        title: String,
        body: String = "",
        appointmentId: Long? = null,
        clientId: Long? = null
    ) {
        val app = context.applicationContext as? BarberProApp ?: return
        scope.launch {
            try {
                app.container.notificationDao.insert(
                    NotificationEntity(
                        type = type,
                        title = title,
                        body = body,
                        appointmentId = appointmentId,
                        clientId = clientId
                    )
                )
                // Conserva solo los últimos 200 registros.
                app.container.notificationDao.pruneOlderThan(
                    System.currentTimeMillis() - 60L * 24 * 60 * 60 * 1000
                )
            } catch (_: Exception) { }
        }
    }

    /** Notificación local en el sistema + registro en el historial. */
    fun showAppointmentReminder(
        context: Context,
        appointmentId: Long,
        clientName: String,
        service: String,
        time: String,
        date: String = ""
    ) {
        // La app trabaja en formato 12 h también en los avisos.
        val time12 = DateUtils.formatTime(time)
        val dateShort = if (date.isNotBlank()) DateUtils.formatDateShort(date) else ""
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("appointmentId", appointmentId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, appointmentId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "barberpro_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Recordatorio de cita")
            .setContentText("$clientName · $service · $time12")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Cliente: $clientName\nServicio: $service\n" +
                        (if (dateShort.isNotBlank()) "Fecha: $dateShort\n" else "") +
                        "Hora: $time12\n\n¿Deseas avisarle por WhatsApp?"
                )
            )
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Mismo id por cita: evita notificaciones duplicadas.
        nm.notify(1000000 + appointmentId.toInt(), notification)

        log(
            context, "REMINDER",
            "Recordatorio: cita a las $time12",
            "Cliente: $clientName · Servicio: $service",
            appointmentId = appointmentId
        )
    }

    /** Aviso inmediato (cita nueva, cancelada, modificada). */
    fun showInfo(context: Context, title: String, body: String, appointmentId: Long? = null, type: String = "APPOINTMENT") {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val id = (appointmentId ?: System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        val pi = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "barberpro_general")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notification)

        log(context, type, title, body, appointmentId = appointmentId)
    }
}
