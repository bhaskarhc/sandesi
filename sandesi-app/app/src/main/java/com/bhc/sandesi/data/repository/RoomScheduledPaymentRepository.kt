package com.bhc.sandesi.data.repository

import com.bhc.sandesi.data.local.dao.ScheduledPaymentDao
import com.bhc.sandesi.data.local.mapper.toDomain
import com.bhc.sandesi.data.local.mapper.toEntity
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed [ScheduledPaymentRepository]: calls the DAO and converts entities to domain models. */
class RoomScheduledPaymentRepository @Inject constructor(
    private val dao: ScheduledPaymentDao,
) : ScheduledPaymentRepository {

    override fun observeAll(): Flow<List<ScheduledPayment>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): ScheduledPayment? = dao.getById(id)?.toDomain()

    override suspend fun getPending(): List<ScheduledPayment> = dao.getPending().map { it.toDomain() }

    override suspend fun save(payment: ScheduledPayment): Long = dao.upsert(payment.toEntity())

    override suspend fun updateStatus(id: Long, status: PaymentStatus) = dao.updateStatus(id, status.name)

    override suspend fun delete(id: Long) = dao.delete(id)
}
