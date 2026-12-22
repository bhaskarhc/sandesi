package com.bhc.sandesi.domain.payment

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentsOverviewTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(d: Int, h: Int = 9) = LocalDateTime.of(2026, 12, d, h, 0).atZone(zone).toInstant().toEpochMilli()
    private val now = at(22, 15)

    private fun payment(id: Long, day: Int, amount: Long = 100_00, status: PaymentStatus = PaymentStatus.PENDING) =
        ScheduledPayment(id, "p$id", amount, Recurrence.Once, at(day), status)

    @Test
    fun `groups into attention upcoming and paid with a pending total`() {
        val overview = PaymentsOverviewBuilder.build(
            listOf(payment(1, 25, 500_00), payment(2, 22, 200_00), payment(3, 20, 300_00), payment(4, 10, 999_00, PaymentStatus.PAID)),
            now, zone,
        )
        assertEquals(listOf(3L, 2L), overview.needsAttention.map { it.payment.id }) // overdue first, then today
        assertEquals(listOf(1L), overview.upcoming.map { it.payment.id })
        assertEquals(listOf(4L), overview.paid.map { it.id })
        assertEquals(1000_00L, overview.pendingTotalPaise)
        assertEquals(3, overview.pendingCount)
        assertEquals(3L, overview.next!!.payment.id)
    }

    @Test
    fun `days until due are calendar days not 24 hour blocks`() {
        val overview = PaymentsOverviewBuilder.build(listOf(payment(1, 23)), at(22, 23), zone) // 23:00 tonight, due tomorrow 09:00
        assertEquals(1, overview.upcoming.single().daysUntilDue)
    }

    @Test
    fun `empty list has no next payment`() {
        val overview = PaymentsOverviewBuilder.build(emptyList(), now, zone)
        assertNull(overview.next)
        assertEquals(0L, overview.pendingTotalPaise)
    }

    @Test
    fun `due labels read naturally`() {
        assertEquals("Overdue by 3 days", DueLabel.of(-3))
        assertEquals("Overdue by 1 day", DueLabel.of(-1))
        assertEquals("Due today", DueLabel.of(0))
        assertEquals("Due tomorrow", DueLabel.of(1))
        assertEquals("Due in 12 days", DueLabel.of(12))
    }
}
