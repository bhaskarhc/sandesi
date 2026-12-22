package com.bhc.sandesi.data.local.mapper

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class MappersTest {
    @Test
    fun `monthly payment survives a round trip`() {
        val rent = ScheduledPayment(7, "Rent", 20_000_00, Recurrence.Monthly(1), 123L, PaymentStatus.PAID)
        assertEquals(rent, rent.toEntity().toDomain())
    }

    @Test
    fun `one-off payment survives a round trip`() {
        val bill = ScheduledPayment(0, "Bill", 500_00, Recurrence.Once, 5L)
        assertEquals(bill, bill.toEntity().toDomain())
    }

    @Test
    fun `transaction survives a round trip`() {
        val tx = ParsedTransaction("9", IngestionSource.GMAIL, TransactionDirection.CREDIT, 100, "R1", "Raj", 42L)
        assertEquals(tx, tx.toEntity("fp").toDomain())
    }
}
