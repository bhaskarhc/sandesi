package com.bhc.sandesi.testing

import com.bhc.sandesi.domain.entitlement.EntitlementStore
import com.bhc.sandesi.domain.entitlement.Plan
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.SmsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory SMS store so UI tests do not depend on the phone's real messages or permissions. */
@Singleton
class FakeSmsRepository @Inject constructor() : SmsRepository {
    private val messages = MutableStateFlow<List<SmsEntry>>(emptyList())
    val sent = mutableListOf<Pair<String, String>>()

    fun seed(vararg entries: SmsEntry) {
        messages.value = entries.toList()
    }

    override fun observeAllMessages(): Flow<List<SmsEntry>> = messages

    override fun observeThread(threadId: Long): Flow<List<SmsEntry>> =
        messages.map { list -> list.filter { it.threadId == threadId }.sortedBy { it.timestampMillis } }

    override suspend fun deleteMessages(ids: List<Long>): Int {
        val before = messages.value.size
        messages.value = messages.value.filterNot { it.id in ids }
        return before - messages.value.size
    }

    override suspend fun send(address: String, body: String) {
        sent += address to body
        val threadId = messages.value.firstOrNull { it.address == address }?.threadId ?: 99L
        messages.value = messages.value + SmsEntry(
            id = (messages.value.maxOfOrNull { it.id } ?: 0) + 1,
            threadId = threadId,
            address = address,
            body = body,
            timestampMillis = System.currentTimeMillis(),
            direction = SmsDirection.OUTGOING,
            isRead = true,
        )
    }

    override suspend fun markThreadRead(threadId: Long) {
        messages.value = messages.value.map { if (it.threadId == threadId) it.copy(isRead = true) else it }
    }
}

/** A plan the test can flip between FREE and PRO at any moment. */
@Singleton
class FakeEntitlementStore @Inject constructor() : EntitlementStore {
    val state = MutableStateFlow(Plan.PRO)
    override val plan: Flow<Plan> = state
}

/** Records reminder scheduling instead of arming real alarms, so tests never fire notifications later. */
@Singleton
class RecordingReminderScheduler @Inject constructor() : ReminderScheduler {
    val scheduled = mutableMapOf<Long, Long>()
    override fun schedule(payment: ScheduledPayment, atMillis: Long) {
        scheduled[payment.id] = atMillis
    }

    override fun cancel(paymentId: Long) {
        scheduled.remove(paymentId)
    }
}
