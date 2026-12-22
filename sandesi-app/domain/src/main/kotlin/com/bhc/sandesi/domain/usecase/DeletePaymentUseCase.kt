package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository

/** Removes a payment: cancels its reminder, deletes its calendar event, then deletes the record. */
class DeletePaymentUseCase(
    private val payments: ScheduledPaymentRepository,
    private val reminders: ReminderScheduler,
    private val listener: PaymentLifecycleListener = PaymentLifecycleListener.None,
) {
    suspend operator fun invoke(paymentId: Long) {
        val payment = payments.getById(paymentId) ?: return
        reminders.cancel(paymentId)
        listener.onDeleted(payment) // before the row disappears, while we still know the event id
        payments.delete(paymentId)
    }
}
