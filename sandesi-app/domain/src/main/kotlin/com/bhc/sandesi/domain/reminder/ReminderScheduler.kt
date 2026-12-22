package com.bhc.sandesi.domain.reminder

import com.bhc.sandesi.domain.model.ScheduledPayment

/**
 * Contract for "ring me at this time about this payment". The domain only says WHAT it needs;
 * the Android implementation (AlarmManager) lives in the app module, so business logic stays
 * testable with a fake that just records the calls.
 */
interface ReminderScheduler {
    /** Schedules (or re-schedules) a reminder for [payment] at [atMillis], replacing any earlier one. */
    fun schedule(payment: ScheduledPayment, atMillis: Long = payment.dueAtMillis)

    fun cancel(paymentId: Long)
}
