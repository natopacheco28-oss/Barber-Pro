package com.barberpro.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "business")
data class BusinessEntity(
    @PrimaryKey val id: Long = 1,
    val name: String = "Barber Pro",
    val address: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val logoPath: String? = null,
    val currency: String = "MXN",
    val taxRate: Double = 0.0,
    val defaultAppointmentDuration: Int = 30,
    val bufferMinutes: Int = 5,
    val openTime: String = "09:00",
    val closeTime: String = "20:00",
    val workingDays: String = "1,2,3,4,5,6",
    val reminderIntervals: String = "24h,2h,1h,30m,20m,10m,0",
    val loyaltyEnabled: Boolean = true
)

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val photoPath: String? = null,
    val birthDate: String? = null,
    val registeredAt: Long = System.currentTimeMillis(),
    val preferences: String = "",
    val notes: String = "",
    val totalSpent: Double = 0.0,
    val visits: Int = 0,
    val points: Int = 0
)

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val price: Double,
    val durationMinutes: Int,
    val category: String = "General",
    val photoPath: String? = null,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(tableName = "barbers")
data class BarberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val photoPath: String? = null,
    val specialties: String = "",
    val workSchedule: String = "",
    val restDays: String = "",
    val services: String = "",
    val isActive: Boolean = true,
    val commissionType: String = "PERCENT", // PERCENT | FIXED
    val commissionValue: Double = 0.0
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val barberId: Long,
    val serviceIds: String, // comma separated
    val date: String, // yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val durationMinutes: Int,
    val price: Double,
    val discount: Double = 0.0,
    val rewardId: Long? = null,
    val status: String = "PENDING", // PENDING, CONFIRMED, IN_PROGRESS, FINISHED, CANCELED, NO_SHOW
    val observations: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appointmentId: Long? = null,
    val clientId: Long? = null,
    val barberId: Long? = null,
    val items: String, // JSON-ish description
    val subtotal: Double,
    val discount: Double = 0.0,
    val rewardDiscount: Double = 0.0,
    val total: Double,
    val paymentMethods: String, // e.g. "CASH:100, CARD:50"
    val pointsEarned: Int = 0,
    val rewardRedeemedId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val folio: String = ""
)

@Entity(tableName = "cash_registers")
data class CashRegisterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val openedAt: Long,
    val closedAt: Long? = null,
    val openingAmount: Double = 0.0,
    val closingAmount: Double? = null,
    val expectedAmount: Double? = null,
    val difference: Double? = null,
    val status: String = "OPEN" // OPEN, CLOSED
)

@Entity(tableName = "cash_movements")
data class CashMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val registerId: Long,
    val type: String, // IN, OUT, SALE, REFUND
    val amount: Double,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "loyalty_rules")
data class LoyaltyRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pointsPerVisit: Int = 0,
    val pointsPerPeso: Double = 0.0,
    val specificServicePoints: String = "", // serviceId:points,...
    val pointValue: Double = 1.0, // monetary value per point
    val minRedeemPoints: Int = 0,
    val pointsExpiryDays: Int = 0,
    val isActive: Boolean = true
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val imagePath: String? = null,
    val type: String = "DISCOUNT", // DISCOUNT, FREE_SERVICE, PREMIUM
    val conditionType: String = "VISITS", // VISITS, POINTS, SPENT, SERVICE, COMBO
    val conditionValue: Double = 0.0,
    val pointsRequired: Int = 0,
    val visitsRequired: Int = 0,
    val spentRequired: Double = 0.0,
    val serviceId: Long? = null,
    val rewardValue: Double = 0.0, // discount amount or percent
    val rewardPercent: Double = 0.0,
    val freeServiceId: Long? = null,
    val validityDays: Int = 0,
    val maxRedemptions: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "client_rewards")
data class ClientRewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val rewardId: Long,
    val unlockedAt: Long = System.currentTimeMillis(),
    val redeemedAt: Long? = null,
    val isRedeemed: Boolean = false,
    val appointmentId: Long? = null
)

@Entity(tableName = "whatsapp_logs")
data class WhatsAppLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val appointmentId: Long? = null,
    val type: String, // CONFIRMATION, REMINDER
    val status: String = "PREPARED", // PREPARED, SENT, PENDING
    val createdAt: Long = System.currentTimeMillis(),
    val confirmedAt: Long? = null
)

@Entity(tableName = "blocked_times")
data class BlockedTimeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barberId: Long? = null,
    val date: String,
    val startTime: String,
    val endTime: String,
    val reason: String = ""
)

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val name: String = ""
)

/** Historial del centro de notificaciones. */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // APPOINTMENT, REMINDER, WHATSAPP, SYSTEM
    val title: String,
    val body: String = "",
    val appointmentId: Long? = null,
    val clientId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val read: Boolean = false
)