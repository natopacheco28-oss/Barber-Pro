package com.barberpro.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        HolidayEntity::class,
        NotificationEntity::class
    ],
    version = 3,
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
    abstract fun notificationDao(): NotificationDao

    companion object {
        /** v1 → v2: agrega la tabla de historial de notificaciones. Sin migraciones destructivas. */
        /** v2 -> v3: comisión por barbero (porcentaje o monto fijo por corte). */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE barbers ADD COLUMN commissionType TEXT NOT NULL DEFAULT 'PERCENT'")
                db.execSQL("ALTER TABLE barbers ADD COLUMN commissionValue REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notifications` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, " +
                        "`appointmentId` INTEGER, " +
                        "`clientId` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`read` INTEGER NOT NULL)"
                )
            }
        }
    }
}
