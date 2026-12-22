package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository

/** Edits an existing payment: saves the changes, re-arms its reminder and updates the calendar event. */
class UpdatePaymentUseCase(
    private val payments: ScheduledPaymentRepository,
    private val reminders: ReminderScheduler,
    private val listener: PaymentLifecycleListener = PaymentLifecycleListener.None,
) {
    /** Returns `false` when the payment no longer exists. Throws [IllegalArgumentException] for invalid input. */
    suspend operator fun invoke(
        paymentId: Long,
        title: String,
        amountPaise: Long,
        recurrence: Recurrence,
        dueAtMillis: Long,
        payeeUpi: String?,
    ): Boolean {
        require(title.isNotBlank()) { "Title must not be blank" }
        val existing = payments.getById(paymentId) ?: return false

        val updated: ScheduledPayment = existing.copy(
            title = title.trim(),
            amountPaise = amountPaise,
            recurrence = recurrence,
            dueAtMillis = dueAtMillis,
            payeeUpi = payeeUpi?.trim()?.ifBlank { null },
        )
        payments.save(updated)
        if (updated.status == PaymentStatus.PENDING) reminders.schedule(updated) else reminders.cancel(paymentId)
        listener.onUpdated(updated)
        return true
    }
}
