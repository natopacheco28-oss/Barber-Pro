package com.barberpro.app.data.local.dao

import androidx.room.*
import com.barberpro.app.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessDao {
    @Query("SELECT * FROM business WHERE id = 1")
    fun getBusiness(): Flow<BusinessEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(business: BusinessEntity)

    @Query("UPDATE business SET logoPath = :path WHERE id = 1")
    suspend fun updateLogo(path: String?)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY fullName ASC")
    fun getAll(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getById(id: Long): ClientEntity?

    @Query("SELECT * FROM clients WHERE fullName LIKE '%' || :q || '%' OR phone LIKE '%' || :q || '%'")
    fun search(q: String): Flow<List<ClientEntity>>

    @Insert
    suspend fun insert(client: ClientEntity): Long

    @Update
    suspend fun update(client: ClientEntity)

    @Delete
    suspend fun delete(client: ClientEntity)

    @Query("SELECT COUNT(*) FROM clients")
    fun count(): Flow<Int>
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM services ORDER BY sortOrder ASC, name ASC")
    fun getAll(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE isActive = 1 ORDER BY sortOrder ASC")
    fun getActive(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE id = :id")
    suspend fun getById(id: Long): ServiceEntity?

    @Insert
    suspend fun insert(service: ServiceEntity): Long

    @Update
    suspend fun update(service: ServiceEntity)

    @Delete
    suspend fun delete(service: ServiceEntity)
}

@Dao
interface BarberDao {
    @Query("SELECT * FROM barbers ORDER BY name ASC")
    fun getAll(): Flow<List<BarberEntity>>

    @Query("SELECT * FROM barbers WHERE isActive = 1")
    fun getActive(): Flow<List<BarberEntity>>

    @Query("SELECT * FROM barbers WHERE id = :id")
    suspend fun getById(id: Long): BarberEntity?

    @Insert
    suspend fun insert(barber: BarberEntity): Long

    @Update
    suspend fun update(barber: BarberEntity)

    @Delete
    suspend fun delete(barber: BarberEntity)
}

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY date ASC, startTime ASC")
    fun getAll(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE date = :date ORDER BY startTime ASC")
    fun getByDate(date: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE date BETWEEN :from AND :to ORDER BY date ASC, startTime ASC")
    fun getByDateRange(from: String, to: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id")
    suspend fun getById(id: Long): AppointmentEntity?

    @Query("SELECT * FROM appointments WHERE clientId = :clientId ORDER BY date DESC")
    fun getByClient(clientId: Long): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE barberId = :barberId AND date = :date ORDER BY startTime ASC")
    fun getByBarberAndDate(barberId: Long, date: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE status IN ('PENDING','CONFIRMED','IN_PROGRESS') AND date >= :today ORDER BY date ASC, startTime ASC")
    fun getUpcoming(today: String): Flow<List<AppointmentEntity>>

    @Query("SELECT COUNT(*) FROM appointments WHERE date = :date")
    fun countByDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM appointments WHERE status = 'FINISHED' AND date = :date")
    fun finishedCountByDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM appointments WHERE status = 'CANCELED' AND date = :date")
    fun canceledCountByDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM appointments WHERE status = 'PENDING' AND date = :date")
    fun pendingCountByDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM appointments WHERE status = 'CONFIRMED' AND date = :date")
    fun confirmedCountByDate(date: String): Flow<Int>

    @Insert
    suspend fun insert(appt: AppointmentEntity): Long

    @Update
    suspend fun update(appt: AppointmentEntity)

    @Delete
    suspend fun delete(appt: AppointmentEntity)

    @Query("SELECT * FROM appointments WHERE date = :date AND barberId = :barberId AND status NOT IN ('CANCELED') AND ((startTime < :end AND endTime > :start))")
    suspend fun findConflicts(barberId: Long, date: String, start: String, end: String): List<AppointmentEntity>
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY createdAt DESC")
    fun getAll(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE createdAt BETWEEN :from AND :to ORDER BY createdAt DESC")
    fun getByRange(from: Long, to: Long): Flow<List<SaleEntity>>

    @Insert
    suspend fun insert(sale: SaleEntity): Long

    @Query("SELECT COALESCE(SUM(total),0) FROM sales WHERE createdAt BETWEEN :from AND :to")
    suspend fun totalByRange(from: Long, to: Long): Double

    @Query("SELECT COUNT(*) FROM sales WHERE createdAt BETWEEN :from AND :to")
    suspend fun countByRange(from: Long, to: Long): Int
}

@Dao
interface CashRegisterDao {
    @Query("SELECT * FROM cash_registers ORDER BY openedAt DESC")
    fun getAll(): Flow<List<CashRegisterEntity>>

    @Query("SELECT * FROM cash_registers WHERE status = 'OPEN' LIMIT 1")
    fun getOpen(): Flow<CashRegisterEntity?>

    @Insert
    suspend fun insert(reg: CashRegisterEntity): Long

    @Update
    suspend fun update(reg: CashRegisterEntity)
}

@Dao
interface CashMovementDao {
    @Query("SELECT * FROM cash_movements WHERE registerId = :registerId ORDER BY createdAt DESC")
    fun getByRegister(registerId: Long): Flow<List<CashMovementEntity>>

    @Insert
    suspend fun insert(movement: CashMovementEntity): Long
}

@Dao
interface LoyaltyRuleDao {
    @Query("SELECT * FROM loyalty_rules")
    fun getAll(): Flow<List<LoyaltyRuleEntity>>

    @Query("SELECT * FROM loyalty_rules WHERE isActive = 1 LIMIT 1")
    fun getActive(): Flow<LoyaltyRuleEntity?>

    @Insert
    suspend fun insert(rule: LoyaltyRuleEntity): Long

    @Update
    suspend fun update(rule: LoyaltyRuleEntity)

    @Delete
    suspend fun delete(rule: LoyaltyRuleEntity)
}

@Dao
interface RewardDao {
    @Query("SELECT * FROM rewards ORDER BY name ASC")
    fun getAll(): Flow<List<RewardEntity>>

    @Query("SELECT * FROM rewards WHERE isActive = 1")
    fun getActive(): Flow<List<RewardEntity>>

    @Insert
    suspend fun insert(reward: RewardEntity): Long

    @Update
    suspend fun update(reward: RewardEntity)

    @Delete
    suspend fun delete(reward: RewardEntity)
}

@Dao
interface ClientRewardDao {
    @Query("SELECT * FROM client_rewards WHERE clientId = :clientId")
    fun getByClient(clientId: Long): Flow<List<ClientRewardEntity>>

    @Query("SELECT * FROM client_rewards WHERE clientId = :clientId AND isRedeemed = 0")
    fun getAvailable(clientId: Long): Flow<List<ClientRewardEntity>>

    @Insert
    suspend fun insert(cr: ClientRewardEntity): Long

    @Update
    suspend fun update(cr: ClientRewardEntity)
}

@Dao
interface WhatsAppLogDao {
    @Query("SELECT * FROM whatsapp_logs ORDER BY createdAt DESC")
    fun getAll(): Flow<List<WhatsAppLogEntity>>

    @Insert
    suspend fun insert(log: WhatsAppLogEntity): Long

    @Update
    suspend fun update(log: WhatsAppLogEntity)

    @Query("UPDATE whatsapp_logs SET status = 'SENT', confirmedAt = :at WHERE id = :id")
    suspend fun markSent(id: Long, at: Long)
}

@Dao
interface BlockedTimeDao {
    @Query("SELECT * FROM blocked_times WHERE date = :date")
    fun getByDate(date: String): Flow<List<BlockedTimeEntity>>

    @Insert
    suspend fun insert(bt: BlockedTimeEntity): Long

    @Delete
    suspend fun delete(bt: BlockedTimeEntity)
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays")
    fun getAll(): Flow<List<HolidayEntity>>

    @Insert
    suspend fun insert(h: HolidayEntity): Long

    @Delete
    suspend fun delete(h: HolidayEntity)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun getAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE read = 0")
    fun unreadCount(): Flow<Int>

    @Insert
    suspend fun insert(n: NotificationEntity): Long

    @Query("UPDATE notifications SET read = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE createdAt < :cutoff")
    suspend fun pruneOlderThan(cutoff: Long)
}