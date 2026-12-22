package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.matching.RecurrenceCalculator
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import java.time.ZoneId

/**
 * Marks a payment PAID. Used by both paths: automatic (a confirmation SMS/email matched) and
 * manual (the user tapped "Mark Paid" in a notification or widget), so the behaviour is identical.
 *
 * Steps: set PAID -> cancel its reminder -> if it recurs, create the next PENDING occurrence
 * (kept as separate history rows) and schedule its reminder.
 */
class CompletePaymentUseCase(
    private val payments: ScheduledPaymentRepository,
    private val reminders: ReminderScheduler,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val listener: PaymentLifecycleListener = PaymentLifecycleListener.None,
) {
    suspend operator fun invoke(paymentId: Long) {
        val payment = payments.getById(paymentId) ?: return
        if (payment.status == PaymentStatus.PAID) return // already done: tapping twice is harmless

        payments.updateStatus(paymentId, PaymentStatus.PAID)
        reminders.cancel(paymentId)
        listener.onCompleted(payment.copy(status = PaymentStatus.PAID))

        val nextDue = RecurrenceCalculator.nextDue(payment.dueAtMillis, payment.recurrence, zone) ?: return
        // id = 0 means "insert a new row". The next occurrence is a new calendar event, so drop the old event id.
        val next = payment.copy(id = 0, dueAtMillis = nextDue, status = PaymentStatus.PENDING, calendarEventId = null)
        val saved = next.copy(id = payments.save(next))
        reminders.schedule(saved)
        listener.onCreated(saved)
    }
}
