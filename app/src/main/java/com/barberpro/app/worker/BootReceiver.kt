package com.barberpro.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Reschedule pending reminders would go here; requires DB access.
            // For now, WorkManager periodic task handles re-evaluation.
        }
    }
}