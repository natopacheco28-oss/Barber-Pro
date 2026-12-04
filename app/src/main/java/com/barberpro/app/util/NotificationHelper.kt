package com.barberpro.app.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.barberpro.app.MainActivity

object NotificationHelper {
    fun showAppointmentReminder(context: Context, appointmentId: Long, clientName: String, service: String, time: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("appointmentId", appointmentId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, appointmentId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, "barberpro_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("BARBER PRO - Recordatorio de cita")
            .setContentText("Cliente: $clientName. Servicio: $service. Hora: $time.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Cliente: $clientName.\nServicio: $service.\nHora: $time.\n\n¿Deseas recordar su cita por WhatsApp?"))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(appointmentId.toInt(), notification)
    }
}