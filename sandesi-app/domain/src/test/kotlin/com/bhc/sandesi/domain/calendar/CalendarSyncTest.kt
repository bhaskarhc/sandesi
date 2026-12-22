package com.bhc.sandesi.domain.calendar

import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.DeletePaymentUseCase
import com.bhc.sandesi.domain.usecase.FakeReminderScheduler
import com.bhc.sandesi.domain.usecase.FakeScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.SchedulePaymentUseCase
import com.bhc.sandesi.domain.usecase.UpdatePaymentUseCase
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeCalendar : CalendarRemote {
    val events = mutableMapOf<String, CalendarEvent>()
    var failing = false
    private var next = 1

    override suspend fun create(event: CalendarEvent): String {
        if (failing) throw IOException("offline")
        return "evt${next++}".also { events[it] = event }
    }

    override suspend fun update(eventId: String, event: CalendarEvent) {
        if (failing) throw IOException("offline")
        events[eventId] = event
    }

    override suspend fun delete(eventId: String) {
        if (failing) throw IOException("offline")
        events.remove(eventId)
    }
}

class CalendarSyncTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(m: Int, d: Int) = LocalDateTime.of(2026, m, d, 9, 0).atZone(zone).toInstant().toEpochMilli()

    private val payments = FakeScheduledPaymentRepository()
    private val reminders = FakeReminderScheduler()
    private val calendar = FakeCalendar()
    private var enabled = true
    private val sync = CalendarSync(calendar, payments) { enabled }

    private val schedule = SchedulePaymentUseCase(payments, reminders, sync)
    private val update = UpdatePaymentUseCase(payments, reminders, sync)
    private val delete = DeletePaymentUseCase(payments, reminders, sync)
    private val complete = CompletePaymentUseCase(payments, reminders, zone, sync)

    @Test
    fun `creating a payment creates a calendar event and stores its id`() = runBlocking {
        val id = schedule("Rent", 20_000_00, Recurrence.Once, at(3, 1))

        val event = calendar.events.values.single()
        assertEquals("Pay: Rent (Rs 20000)", event.title)
        assertEquals(at(3, 1), event.startMillis)
        assertNotNull(payments.getById(id)!!.calendarEventId)
    }

    @Test
    fun `editing a payment updates the same event`() = runBlocking {
        val id = schedule("Rent", 20_000_00, Recurrence.Once, at(3, 1))
        update(id, "Rent", 21_000_50, Recurrence.Once, at(3, 5), null)

        val event = calendar.events.values.single() // still one event, modified in place
        assertEquals("Pay: Rent (Rs 21000.50)", event.title)
        assertEquals(at(3, 5), event.startMillis)
    }

    @Test
    fun `completing marks the event paid and creates next month's event`() = runBlocking {
        val id = schedule("Rent", 20_000_00, Recurrence.Monthly(1), at(3, 1))
        val firstEventId = payments.getById(id)!!.calendarEventId!!

        complete(id)

        assertEquals("Paid: Rent (Rs 20000)", calendar.events.getValue(firstEventId).title)
        assertEquals(2, calendar.events.size)
        val next = payments.getPending().single()
        assertEquals(at(4, 1), calendar.events.getValue(next.calendarEventId!!).startMillis)
    }

    @Test
    fun `deleting a payment deletes its event`() = runBlocking {
        val id = schedule("Rent", 100, Recurrence.Once, at(3, 1))
        delete(id)
        assertTrue(calendar.events.isEmpty())
        assertNull(payments.getById(id))
    }

    @Test
    fun `disabled calendar does nothing`() = runBlocking {
        enabled = false
        schedule("Rent", 100, Recurrence.Once, at(3, 1))
        assertTrue(calendar.events.isEmpty())
    }

    @Test
    fun `calendar failure never breaks the payment and backfill repairs it`() = runBlocking {
        calendar.failing = true
        val id = schedule("Rent", 100, Recurrence.Once, at(3, 1)) // must not throw
        assertNull(payments.getById(id)!!.calendarEventId)
        assertEquals(PaymentStatus.PENDING, payments.getById(id)!!.status)

        calendar.failing = false
        sync.backfill()
        assertNotNull(payments.getById(id)!!.calendarEventId)
        assertEquals(1, calendar.events.size)
    }
}
