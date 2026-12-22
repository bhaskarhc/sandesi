package com.bhc.sandesi.domain.widget

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import java.time.Instant
import java.time.ZoneId

/** Where a bill sits relative to "today" in the user's calendar. */
enum class BillBucket { OVERDUE, TODAY, UPCOMING }

data class WidgetBill(val payment: ScheduledPayment, val bucket: BillBucket)

/**
 * Chooses which bills the home-screen widget shows and in what order:
 * overdue first, then due today, then upcoming, each group soonest-first, capped at [limit]
 * because a widget has little room. Pure function, so it is unit-tested without Android.
 */
object WidgetBillsSelector {
    fun select(payments: List<ScheduledPayment>, nowMillis: Long, zone: ZoneId, limit: Int): List<WidgetBill> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return payments
            .filter { it.status == PaymentStatus.PENDING }
            .map { payment ->
                val dueDay = Instant.ofEpochMilli(payment.dueAtMillis).atZone(zone).toLocalDate()
                val bucket = when {
                    dueDay.isBefore(today) -> BillBucket.OVERDUE
                    dueDay == today -> BillBucket.TODAY
                    else -> BillBucket.UPCOMING
                }
                WidgetBill(payment, bucket)
            }
            // Enum order is OVERDUE < TODAY < UPCOMING, so sorting by the enum gives the wanted grouping.
            .sortedWith(compareBy({ it.bucket }, { it.payment.dueAtMillis }))
            .take(limit)
    }
}
