package com.bhc.sandesi.domain.calendar

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import java.io.IOException

/**
 * Mirrors scheduled payments into the user's calendar: create when a payment is added, update when
 * it is edited or paid, delete when removed.
 *
 * Design rules:
 *  - Calendar is a convenience. If the user has not connected it, every call is a no-op.
 *  - A calendar/network failure must never break the payment itself, so errors are swallowed here;
 *    [backfill] (run on connect and on "Sync now") later creates any events that are still missing.
 *  - The event id is stored on the payment so later updates and deletes target the right event.
 */
class CalendarSync(
    private val remote: CalendarRemote,
    private val payments: ScheduledPaymentRepository,
    private val isEnabled: suspend () -> Boolean,
) : PaymentLifecycleListener {

    override suspend fun onCreated(payment: ScheduledPayment) = ifEnabled { createEvent(payment) }

    override suspend fun onUpdated(payment: ScheduledPayment) = ifEnabled {
        val eventId = payments.getById(payment.id)?.calendarEventId ?: return@ifEnabled createEvent(payment)
        remote.update(eventId, toEvent(payment))
    }

    override suspend fun onCompleted(payment: ScheduledPayment) = ifEnabled {
        val eventId = payment.calendarEventId ?: payments.getById(payment.id)?.calendarEventId ?: return@ifEnabled
        remote.update(eventId, toEvent(payment.copy(status = PaymentStatus.PAID)))
    }

    override suspend fun onDeleted(payment: ScheduledPayment) = ifEnabled {
        payment.calendarEventId?.let { remote.delete(it) }
    }

    /** Creates events for every pending payment that has none yet. */
    suspend fun backfill() = ifEnabled {
        payments.getPending().filter { it.calendarEventId == null }.forEach { createEvent(it) }
    }

    private suspend fun createEvent(payment: ScheduledPayment) {
        val eventId = remote.create(toEvent(payment))
        payments.save(payments.getById(payment.id)?.copy(calendarEventId = eventId) ?: return)
    }

    private suspend fun ifEnabled(block: suspend () -> Unit) {
        if (!isEnabled()) return
        try {
            block()
        } catch (_: IOException) {
            // Offline or Google unavailable: skip; backfill() repairs it later.
        }
    }

    private fun toEvent(payment: ScheduledPayment): CalendarEvent {
        val prefix = if (payment.status == PaymentStatus.PAID) "Paid: " else "Pay: "
        return CalendarEvent(
            title = "$prefix${payment.title} (${formatRupees(payment.amountPaise)})",
            description = "Scheduled by Sandesi.",
            startMillis = payment.dueAtMillis,
            endMillis = payment.dueAtMillis + EVENT_LENGTH_MILLIS,
        )
    }

    // Plain "Rs 20000" / "Rs 199.50": enough for a calendar title and free of locale dependencies.
    private fun formatRupees(paise: Long): String =
        if (paise % 100 == 0L) "Rs ${paise / 100}" else "Rs ${paise / 100}.${(paise % 100).toString().padStart(2, '0')}"

    private companion object {
        const val EVENT_LENGTH_MILLIS = 30 * 60 * 1000L
    }
}
