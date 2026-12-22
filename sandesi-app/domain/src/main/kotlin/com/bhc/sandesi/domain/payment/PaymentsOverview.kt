package com.bhc.sandesi.domain.payment

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A pending payment together with how many calendar days remain (negative = overdue, 0 = today). */
data class DuePayment(val payment: ScheduledPayment, val daysUntilDue: Int)

/** Everything the Payments screen needs, already grouped and totalled. */
data class PaymentsOverview(
    /** Overdue and due-today payments, most urgent first. */
    val needsAttention: List<DuePayment>,
    val upcoming: List<DuePayment>,
    val paid: List<ScheduledPayment>,
    /** Sum of all pending amounts, in paise. */
    val pendingTotalPaise: Long,
) {
    /** The most urgent pending payment, shown in the hero card. */
    val next: DuePayment? get() = needsAttention.firstOrNull() ?: upcoming.firstOrNull()
    val pendingCount: Int get() = needsAttention.size + upcoming.size
}

/** Pure grouping logic so the screen stays simple and the rules are unit-tested. */
object PaymentsOverviewBuilder {
    fun build(payments: List<ScheduledPayment>, nowMillis: Long, zone: ZoneId): PaymentsOverview {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val (pending, done) = payments.partition { it.status == PaymentStatus.PENDING }

        val due = pending
            .map { payment ->
                val dueDay = Instant.ofEpochMilli(payment.dueAtMillis).atZone(zone).toLocalDate()
                DuePayment(payment, ChronoUnit.DAYS.between(today, dueDay).toInt())
            }
            .sortedBy { it.payment.dueAtMillis }

        return PaymentsOverview(
            needsAttention = due.filter { it.daysUntilDue <= 0 },
            upcoming = due.filter { it.daysUntilDue > 0 },
            paid = done.filter { it.status == PaymentStatus.PAID }.sortedByDescending { it.dueAtMillis },
            pendingTotalPaise = pending.sumOf { it.amountPaise },
        )
    }
}

/** Human wording for a number of days until a due date. */
object DueLabel {
    fun of(daysUntilDue: Int): String =
        when {
            daysUntilDue < -1 -> "Overdue by ${-daysUntilDue} days"
            daysUntilDue == -1 -> "Overdue by 1 day"
            daysUntilDue == 0 -> "Due today"
            daysUntilDue == 1 -> "Due tomorrow"
            else -> "Due in $daysUntilDue days"
        }
}
