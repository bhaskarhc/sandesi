package com.bhc.sandesi.domain.repository

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import kotlinx.coroutines.flow.Flow

/**
 * Storage contract for scheduled payments. The domain and UI depend on this interface only;
 * the Room implementation lives in the app module. Swapping the database later (or faking it
 * in tests) therefore needs no change to business logic.
 *
 * `suspend` functions run off the main thread; `Flow` emits a fresh list whenever data changes.
 */
interface ScheduledPaymentRepository {
    fun observeAll(): Flow<List<ScheduledPayment>>

    suspend fun getById(id: Long): ScheduledPayment?

    suspend fun getPending(): List<ScheduledPayment>

    /** Inserts when `payment.id == 0`, otherwise updates. Returns the row id. */
    suspend fun save(payment: ScheduledPayment): Long

    suspend fun updateStatus(id: Long, status: PaymentStatus)

    suspend fun delete(id: Long)
}
