package com.bhc.sandesi.domain.model

/**
 * A payment the user expects to make, e.g. "House rent, Rs 20,000, monthly on the 1st".
 * The matcher compares incoming [ParsedTransaction]s against PENDING ones and flips
 * [status] to PAID when it finds the confirmation.
 */
data class ScheduledPayment(
    val id: Long,
    val title: String,
    val amountPaise: Long,
    val recurrence: Recurrence,
    /** The current due date (epoch millis). For recurring payments this advances after each PAID. */
    val dueAtMillis: Long,
    val status: PaymentStatus = PaymentStatus.PENDING,
    /** Payee's UPI id (e.g. "landlord@okhdfc") so a notification can offer "Pay via UPI". Optional. */
    val payeeUpi: String? = null,
    /** Id of the matching Google Calendar event, once synced. `null` = not in the calendar. */
    val calendarEventId: String? = null,
) {
    init {
        require(amountPaise > 0) { "amountPaise must be positive, was $amountPaise" }
    }
}
