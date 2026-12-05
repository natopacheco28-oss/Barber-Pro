package com.barberpro.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.barberpro.app.util.NotificationHelper

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appointmentId = intent.getLongExtra("appointmentId", 0L)
        val clientName = intent.getStringExtra("clientName") ?: ""
        val service = intent.getStringExtra("service") ?: ""
        val time = intent.getStringExtra("time") ?: ""
        val date = intent.getStringExtra("date") ?: ""
        NotificationHelper.showAppointmentReminder(
            context, appointmentId, clientName, service, time, date
        )
    }
}
