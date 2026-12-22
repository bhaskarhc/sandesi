package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PaymentUseCasesTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun millis(y: Int, m: Int, d: Int) = LocalDateTime.of(y, m, d, 9, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `scheduling saves the payment and arms a reminder at the due time`() = runBlocking {
        val payments = FakeScheduledPaymentRepository()
        val reminders = FakeReminderScheduler()
        val due = millis(2026, 3, 1)

        val id = SchedulePaymentUseCase(payments, reminders)("  Rent ", 20_000_00, Recurrence.Monthly(1), due, "  ")

        assertEquals("Rent", payments.getById(id)!!.title)
        assertNull(payments.getById(id)!!.payeeUpi) // blank UPI id is stored as null
        assertEquals(due, reminders.scheduled[id])
    }

    @Test
    fun `scheduling rejects a blank title`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SchedulePaymentUseCase(FakeScheduledPaymentRepository(), FakeReminderScheduler())(" ", 100, Recurrence.Once, 0L) }
        }
    }

    @Test
    fun `completing a recurring payment cancels its reminder and arms next month`() = runBlocking {
        val rent = ScheduledPayment(1, "Rent", 20_000_00, Recurrence.Monthly(1), millis(2026, 1, 1))
        val payments = FakeScheduledPaymentRepository(listOf(rent))
        val reminders = FakeReminderScheduler().also { it.scheduled[1] = rent.dueAtMillis }

        CompletePaymentUseCase(payments, reminders, zone)(1)

        assertEquals(PaymentStatus.PAID, payments.getById(1)!!.status)
        val next = payments.getPending().single()
        assertEquals(millis(2026, 2, 1), next.dueAtMillis)
        assertEquals(mapOf(next.id to next.dueAtMillis), reminders.scheduled) // old one cancelled
    }

    @Test
    fun `completing twice does not create duplicate next occurrences`() = runBlocking {
        val rent = ScheduledPayment(1, "Rent", 100, Recurrence.Monthly(1), millis(2026, 1, 1))
        val payments = FakeScheduledPaymentRepository(listOf(rent))
        val complete = CompletePaymentUseCase(payments, FakeReminderScheduler(), zone)

        complete(1)
        complete(1)

        assertEquals(1, payments.getPending().size)
    }

    @Test
    fun `completing a one-off payment leaves nothing pending`() = runBlocking {
        val bill = ScheduledPayment(1, "Bill", 100, Recurrence.Once, millis(2026, 1, 1))
        val payments = FakeScheduledPaymentRepository(listOf(bill))
        CompletePaymentUseCase(payments, FakeReminderScheduler(), zone)(1)
        assertEquals(0, payments.getPending().size)
    }
}
