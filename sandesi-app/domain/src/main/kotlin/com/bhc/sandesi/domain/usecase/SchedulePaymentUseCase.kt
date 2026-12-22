package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.payment.PaymentLifecycleListener
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository

/** Creates a new scheduled payment (e.g. "House rent, Rs 20,000, monthly on the 1st") and arms its reminder. */
class SchedulePaymentUseCase(
    private val payments: ScheduledPaymentRepository,
    private val reminders: ReminderScheduler,
    private val listener: PaymentLifecycleListener = PaymentLifecycleListener.None,
) {
    /** Returns the new payment id. Throws [IllegalArgumentException] for invalid input (blank title, amount <= 0). */
    suspend operator fun invoke(
        title: String,
        amountPaise: Long,
        recurrence: Recurrence,
        dueAtMillis: Long,
        payeeUpi: String? = null,
    ): Long {
        require(title.isNotBlank()) { "Title must not be blank" }
        val payment = ScheduledPayment(
            id = 0,
            title = title.trim(),
            amountPaise = amountPaise,
            recurrence = recurrence,
            dueAtMillis = dueAtMillis,
            payeeUpi = payeeUpi?.trim()?.ifBlank { null }, // blank text means "no UPI id"
        )
        val id = payments.save(payment)
        val saved = payment.copy(id = id)
        reminders.schedule(saved)
        listener.onCreated(saved)
        return id
    }
}
