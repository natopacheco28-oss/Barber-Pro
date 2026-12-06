package com.barberpro.app.data

import android.content.Context
import androidx.room.Room
import com.barberpro.app.data.local.database.BarberProDatabase

class AppContainer(context: Context) {
    val database: BarberProDatabase = Room.databaseBuilder(
        context.applicationContext,
        BarberProDatabase::class.java,
        "barberpro.db"
    )
        .addMigrations(BarberProDatabase.MIGRATION_1_2, BarberProDatabase.MIGRATION_2_3)
        .build()

    val businessDao = database.businessDao()
    val clientDao = database.clientDao()
    val serviceDao = database.serviceDao()
    val barberDao = database.barberDao()
    val appointmentDao = database.appointmentDao()
    val saleDao = database.saleDao()
    val cashRegisterDao = database.cashRegisterDao()
    val cashMovementDao = database.cashMovementDao()
    val loyaltyRuleDao = database.loyaltyRuleDao()
    val rewardDao = database.rewardDao()
    val clientRewardDao = database.clientRewardDao()
    val whatsAppLogDao = database.whatsAppLogDao()
    val blockedTimeDao = database.blockedTimeDao()
    val holidayDao = database.holidayDao()
    val notificationDao = database.notificationDao()
}
