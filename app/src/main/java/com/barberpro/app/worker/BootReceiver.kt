package com.barberpro.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.barberpro.app.BarberProApp
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.NotificationPrefs
import com.barberpro.app.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tras reiniciar el dispositivo se reprograman los recordatorios
 * pendientes de las próximas citas (evita perder alarmas).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? BarberProApp ?: run {
            pendingResult.finish()
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = NotificationPrefs.settings(context).first()
                if (settings.enabled) {
                    val upcoming = app.container.appointmentDao
                        .getUpcoming(DateUtils.today()).first()
                    for (a in upcoming) {
                        if (a.status == "CANCELED") continue
                        val clientName = app.container.clientDao.getById(a.clientId)?.fullName ?: ""
                        val ids = a.serviceIds.split(",").mapNotNull { it.trim().toLongOrNull() }
                        val names = ArrayList<String>()
                        for (id in ids) {
                            app.container.serviceDao.getById(id)?.let { names.add(it.name) }
                        }
                        ReminderScheduler.schedule(
                            context, a.id, clientName, names.joinToString(", "),
                            a.date, a.startTime, settings.minutesBefore
                        )
                    }
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
