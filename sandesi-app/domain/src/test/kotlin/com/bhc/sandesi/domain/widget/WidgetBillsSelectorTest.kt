package com.bhc.sandesi.domain.widget

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetBillsSelectorTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(d: Int, h: Int = 9) = LocalDateTime.of(2026, 12, d, h, 0).atZone(zone).toInstant().toEpochMilli()
    private fun bill(id: Long, due: Long, status: PaymentStatus = PaymentStatus.PENDING) =
        ScheduledPayment(id, "b$id", 100, Recurrence.Once, due, status)

    private val now = at(22, 15) // 22 Dec, 3 PM

    @Test
    fun `orders overdue then today then upcoming and hides paid`() {
        val result = WidgetBillsSelector.select(
            listOf(bill(1, at(25)), bill(2, at(22, 9)), bill(3, at(20)), bill(4, at(21), PaymentStatus.PAID)),
            now, zone, limit = 10,
        )
        assertEquals(listOf(3L, 2L, 1L), result.map { it.payment.id })
        assertEquals(listOf(BillBucket.OVERDUE, BillBucket.TODAY, BillBucket.UPCOMING), result.map { it.bucket })
    }

    @Test
    fun `a bill due earlier today is today not overdue`() {
        assertEquals(BillBucket.TODAY, WidgetBillsSelector.select(listOf(bill(1, at(22, 1))), now, zone, 5).single().bucket)
    }

    @Test
    fun `respects the limit`() {
        assertEquals(2, WidgetBillsSelector.select((1L..5L).map { bill(it, at(23)) }, now, zone, limit = 2).size)
    }
}
