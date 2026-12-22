package com.bhc.sandesi.domain.matching

import com.bhc.sandesi.domain.model.Recurrence
import java.time.Instant
import java.time.ZoneId

/** Works out the next due date of a recurring payment. */
object RecurrenceCalculator {
    /**
     * Returns the due date one period after [currentDueMillis], or `null` for one-off payments.
     * Uses [zone] so "the 1st" means the 1st in the user's local calendar, keeping the time of day.
     */
    fun nextDue(currentDueMillis: Long, recurrence: Recurrence, zone: ZoneId): Long? =
        when (recurrence) {
            Recurrence.Once -> null
            is Recurrence.Monthly ->
                Instant.ofEpochMilli(currentDueMillis).atZone(zone)
                    .plusMonths(1)
                    .withDayOfMonth(recurrence.dayOfMonth)
                    .toInstant()
                    .toEpochMilli()
        }
}
