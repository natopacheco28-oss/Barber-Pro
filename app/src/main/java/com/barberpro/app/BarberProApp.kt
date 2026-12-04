package com.barberpro.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.barberpro.app.data.AppContainer

class BarberProApp : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // logging disabled (timber not available offline)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                "barberpro_reminders",
                "Recordatorios de citas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Recordatorios de citas programadas"
            }
            nm.createNotificationChannel(channel)
            val channel2 = NotificationChannel(
                "barberpro_general",
                "General",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel2)
        }
    }
}