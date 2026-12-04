package com.barberpro.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.barberpro.app.data.local.dao.*
import com.barberpro.app.data.local.entities.*

@Database(
    entities = [
        BusinessEntity::class,
        ClientEntity::class,
        ServiceEntity::class,
        BarberEntity::class,
        AppointmentEntity::class,
        SaleEntity::class,
        CashRegisterEntity::class,
        CashMovementEntity::class,
        LoyaltyRuleEntity::class,
        RewardEntity::class,
        ClientRewardEntity::class,
        WhatsAppLogEntity::class,
        BlockedTimeEntity::class,
        HolidayEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BarberProDatabase : RoomDatabase() {
    abstract fun businessDao(): BusinessDao
    abstract fun clientDao(): ClientDao
    abstract fun serviceDao(): ServiceDao
    abstract fun barberDao(): BarberDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun saleDao(): SaleDao
    abstract fun cashRegisterDao(): CashRegisterDao
    abstract fun cashMovementDao(): CashMovementDao
    abstract fun loyaltyRuleDao(): LoyaltyRuleDao
    abstract fun rewardDao(): RewardDao
    abstract fun clientRewardDao(): ClientRewardDao
    abstract fun whatsAppLogDao(): WhatsAppLogDao
    abstract fun blockedTimeDao(): BlockedTimeDao
    abstract fun holidayDao(): HolidayDao
}