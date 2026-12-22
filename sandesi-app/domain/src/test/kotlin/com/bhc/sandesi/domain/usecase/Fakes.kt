package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory fakes so domain logic is tested without a database. Shared by the use-case tests. */
class FakeTransactionRepository : TransactionRepository {
    private val seen = LinkedHashMap<String, ParsedTransaction>()
    override suspend fun insertIfNew(transaction: ParsedTransaction, fingerprint: String): Boolean =
        seen.putIfAbsent(fingerprint, transaction) == null

    override fun observeRecent(limit: Int): Flow<List<ParsedTransaction>> =
        MutableStateFlow(seen.values.toList().takeLast(limit))

    override fun observeAll(): Flow<List<ParsedTransaction>> = MutableStateFlow(seen.values.toList().reversed())
}

class FakeScheduledPaymentRepository(initial: List<ScheduledPayment> = emptyList()) : ScheduledPaymentRepository {
    private val rows = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    val all: List<ScheduledPayment> get() = rows.value

    override fun observeAll(): Flow<List<ScheduledPayment>> = rows.map { it.sortedBy { p -> p.dueAtMillis } }
    override suspend fun getById(id: Long) = rows.value.firstOrNull { it.id == id }
    override suspend fun getPending() = rows.value.filter { it.status == PaymentStatus.PENDING }
    override suspend fun save(payment: ScheduledPayment): Long {
        val saved = if (payment.id == 0L) payment.copy(id = nextId++) else payment
        rows.value = rows.value.filterNot { it.id == saved.id } + saved
        return saved.id
    }

    override suspend fun updateStatus(id: Long, status: PaymentStatus) {
        rows.value = rows.value.map { if (it.id == id) it.copy(status = status) else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

/** Records scheduler calls so tests can assert "a reminder was armed/cancelled". */
class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableMapOf<Long, Long>() // paymentId -> fire time
    override fun schedule(payment: ScheduledPayment, atMillis: Long) {
        scheduled[payment.id] = atMillis
    }

    override fun cancel(paymentId: Long) {
        scheduled.remove(paymentId)
    }
}
