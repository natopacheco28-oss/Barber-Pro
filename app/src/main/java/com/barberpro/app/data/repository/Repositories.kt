package com.barberpro.app.data.repository

import com.barberpro.app.data.AppContainer
import com.barberpro.app.data.local.entities.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class BusinessRepository(private val c: AppContainer) {
    fun get() = c.businessDao.getBusiness()
    suspend fun upsert(b: BusinessEntity) = c.businessDao.upsert(b)

    /**
     * Guarda el logo conservando el resto de los datos del negocio.
     * Si la fila aún no existe (por ejemplo, una instalación que no pasó
     * por la configuración inicial), se crea para que el logo no se pierda
     * y sí aparezca en los tickets.
     */
    suspend fun updateLogo(path: String?) {
        val existing = c.businessDao.getBusiness().firstOrNull()
        if (existing != null) {
            c.businessDao.upsert(existing.copy(logoPath = path))
        } else {
            c.businessDao.upsert(BusinessEntity(logoPath = path))
        }
    }
}

class ClientRepository(private val c: AppContainer) {
    fun getAll() = c.clientDao.getAll()
    fun search(q: String) = c.clientDao.search(q)
    suspend fun getById(id: Long) = c.clientDao.getById(id)
    suspend fun insert(client: ClientEntity): Long = c.clientDao.insert(client)
    suspend fun update(client: ClientEntity) = c.clientDao.update(client)
    suspend fun delete(client: ClientEntity) = c.clientDao.delete(client)
}

class ServiceRepository(private val c: AppContainer) {
    fun getAll() = c.serviceDao.getAll()
    fun getActive() = c.serviceDao.getActive()
    suspend fun getById(id: Long) = c.serviceDao.getById(id)
    suspend fun insert(s: ServiceEntity): Long = c.serviceDao.insert(s)
    suspend fun update(s: ServiceEntity) = c.serviceDao.update(s)
    suspend fun delete(s: ServiceEntity) = c.serviceDao.delete(s)
}

class BarberRepository(private val c: AppContainer) {
    fun getAll() = c.barberDao.getAll()
    fun getActive() = c.barberDao.getActive()
    suspend fun getById(id: Long) = c.barberDao.getById(id)
    suspend fun insert(b: BarberEntity): Long = c.barberDao.insert(b)
    suspend fun update(b: BarberEntity) = c.barberDao.update(b)
    suspend fun delete(b: BarberEntity) = c.barberDao.delete(b)
}

class AppointmentRepository(private val c: AppContainer) {
    fun getAll() = c.appointmentDao.getAll()
    fun getByDate(date: String) = c.appointmentDao.getByDate(date)
    suspend fun getById(id: Long) = c.appointmentDao.getById(id)
    fun getByClient(clientId: Long) = c.appointmentDao.getByClient(clientId)
    fun getByBarberAndDate(barberId: Long, date: String) = c.appointmentDao.getByBarberAndDate(barberId, date)
    fun getUpcoming(today: String) = c.appointmentDao.getUpcoming(today)
    suspend fun insert(a: AppointmentEntity): Long = c.appointmentDao.insert(a)
    suspend fun update(a: AppointmentEntity) = c.appointmentDao.update(a)
    suspend fun delete(a: AppointmentEntity) = c.appointmentDao.delete(a)
    suspend fun findConflicts(barberId: Long, date: String, start: String, end: String) = c.appointmentDao.findConflicts(barberId, date, start, end)
    fun countByDate(date: String) = c.appointmentDao.countByDate(date)
    fun finishedCountByDate(date: String) = c.appointmentDao.finishedCountByDate(date)
    fun canceledCountByDate(date: String) = c.appointmentDao.canceledCountByDate(date)
    fun pendingCountByDate(date: String) = c.appointmentDao.pendingCountByDate(date)
    fun confirmedCountByDate(date: String) = c.appointmentDao.confirmedCountByDate(date)
    fun getByDateRange(from: String, to: String) = c.appointmentDao.getByDateRange(from, to)
}

class NotificationRepository(private val c: AppContainer) {
    fun getAll() = c.notificationDao.getAll()
    fun unreadCount() = c.notificationDao.unreadCount()
    suspend fun markRead(id: Long) = c.notificationDao.markRead(id)
    suspend fun markAllRead() = c.notificationDao.markAllRead()
}

class SaleRepository(private val c: AppContainer) {
    fun getAll() = c.saleDao.getAll()
    fun getByRange(from: Long, to: Long) = c.saleDao.getByRange(from, to)
    suspend fun insert(s: SaleEntity): Long = c.saleDao.insert(s)
    suspend fun totalByRange(from: Long, to: Long) = c.saleDao.totalByRange(from, to)
    suspend fun countByRange(from: Long, to: Long) = c.saleDao.countByRange(from, to)
    suspend fun countAll() = c.saleDao.countAll()

    /** Folio consecutivo corto (V-00001, V-00002…), no derivado de la fecha. */
    suspend fun nextFolio(prefix: String = "V"): String =
        com.barberpro.app.util.DateUtils.folio(prefix, c.saleDao.countAll() + 1)
}

class CashRepository(private val c: AppContainer) {
    fun getAll() = c.cashRegisterDao.getAll()
    fun getOpen() = c.cashRegisterDao.getOpen()
    suspend fun insert(r: CashRegisterEntity): Long = c.cashRegisterDao.insert(r)
    suspend fun update(r: CashRegisterEntity) = c.cashRegisterDao.update(r)
    fun getMovements(registerId: Long) = c.cashMovementDao.getByRegister(registerId)
    suspend fun addMovement(m: CashMovementEntity): Long = c.cashMovementDao.insert(m)
}

class LoyaltyRepository(private val c: AppContainer) {
    fun getRules() = c.loyaltyRuleDao.getAll()
    fun getActiveRule() = c.loyaltyRuleDao.getActive()
    suspend fun insertRule(r: LoyaltyRuleEntity): Long = c.loyaltyRuleDao.insert(r)
    suspend fun updateRule(r: LoyaltyRuleEntity) = c.loyaltyRuleDao.update(r)
    suspend fun deleteRule(r: LoyaltyRuleEntity) = c.loyaltyRuleDao.delete(r)
    fun getRewards() = c.rewardDao.getAll()
    fun getActiveRewards() = c.rewardDao.getActive()
    suspend fun insertReward(r: RewardEntity): Long = c.rewardDao.insert(r)
    suspend fun updateReward(r: RewardEntity) = c.rewardDao.update(r)
    suspend fun deleteReward(r: RewardEntity) = c.rewardDao.delete(r)
    fun getClientRewards(clientId: Long) = c.clientRewardDao.getByClient(clientId)
    fun getAvailableRewards(clientId: Long) = c.clientRewardDao.getAvailable(clientId)
    suspend fun insertClientReward(cr: ClientRewardEntity): Long = c.clientRewardDao.insert(cr)
    suspend fun updateClientReward(cr: ClientRewardEntity) = c.clientRewardDao.update(cr)
}

class WhatsAppRepository(private val c: AppContainer) {
    fun getLogs() = c.whatsAppLogDao.getAll()
    suspend fun insert(log: WhatsAppLogEntity): Long = c.whatsAppLogDao.insert(log)
    suspend fun update(log: WhatsAppLogEntity) = c.whatsAppLogDao.update(log)
    suspend fun markSent(id: Long) = c.whatsAppLogDao.markSent(id, System.currentTimeMillis())
}

class BlockedTimeRepository(private val c: AppContainer) {
    fun getByDate(date: String) = c.blockedTimeDao.getByDate(date)
    suspend fun insert(bt: BlockedTimeEntity): Long = c.blockedTimeDao.insert(bt)
    suspend fun delete(bt: BlockedTimeEntity) = c.blockedTimeDao.delete(bt)
}

class HolidayRepository(private val c: AppContainer) {
    fun getAll() = c.holidayDao.getAll()
    suspend fun insert(h: HolidayEntity): Long = c.holidayDao.insert(h)
    suspend fun delete(h: HolidayEntity) = c.holidayDao.delete(h)
}