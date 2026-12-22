package com.bhc.sandesi.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Verifies the models reject invalid data at construction time. */
class ModelValidationTest {

    @Test
    fun `monthly recurrence accepts day 1 to 28`() {
        assertEquals(1, Recurrence.Monthly(1).dayOfMonth)
        assertEquals(28, Recurrence.Monthly(28).dayOfMonth)
    }

    @Test
    fun `monthly recurrence rejects day 29 and day 0`() {
        assertThrows(IllegalArgumentException::class.java) { Recurrence.Monthly(29) }
        assertThrows(IllegalArgumentException::class.java) { Recurrence.Monthly(0) }
    }

    @Test
    fun `parsed transaction rejects non-positive amount`() {
        assertThrows(IllegalArgumentException::class.java) {
            ParsedTransaction("1", IngestionSource.SMS, TransactionDirection.DEBIT, 0, null, null, 0L)
        }
    }

    @Test
    fun `scheduled payment defaults to pending`() {
        val rent = ScheduledPayment(1, "Rent", 20_000_00, Recurrence.Monthly(1), dueAtMillis = 0L)
        assertEquals(PaymentStatus.PENDING, rent.status)
    }
}
