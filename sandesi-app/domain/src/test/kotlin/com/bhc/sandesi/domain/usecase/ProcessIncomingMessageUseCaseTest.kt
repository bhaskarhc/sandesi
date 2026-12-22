package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** End-to-end tests of the rent scenario: schedule -> SMS/email arrives -> auto-complete. */
class ProcessIncomingMessageUseCaseTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun millis(y: Int, m: Int, d: Int, h: Int = 10) =
        LocalDateTime.of(y, m, d, h, 0).atZone(zone).toInstant().toEpochMilli()

    private val rent = ScheduledPayment(1, "House rent", 20_000_00, Recurrence.Monthly(1), millis(2026, 1, 1, 9))
    private val parser = RuleBasedMessageParser(ParserRuleLoader.loadDefault())

    private fun useCase(
        payments: FakeScheduledPaymentRepository,
        txs: FakeTransactionRepository = FakeTransactionRepository(),
        reminders: FakeReminderScheduler = FakeReminderScheduler(),
    ) = ProcessIncomingMessageUseCase(parser, txs, payments, CompletePaymentUseCase(payments, reminders, zone))

    private val rentSms = RawIncomingMessage(
        "sms-1", IngestionSource.SMS, "VM-HDFCBK",
        null, "Sent Rs.20000.00 From HDFC Bank A/C *1234 To RAJESH HOUSE On 01/01/26 Ref 434512345678", millis(2026, 1, 1),
    )

    @Test
    fun `rent sms completes reminder and schedules next month`() = runBlocking {
        val payments = FakeScheduledPaymentRepository(listOf(rent))
        val result = useCase(payments)(rentSms)

        assertTrue(result is ProcessResult.AutoCompleted)
        assertEquals(PaymentStatus.PAID, payments.getById(1)!!.status)
        val next = payments.getPending().single()
        assertEquals(millis(2026, 2, 1, 9), next.dueAtMillis)
    }

    @Test
    fun `same payment arriving by email afterwards is a duplicate`() = runBlocking {
        val payments = FakeScheduledPaymentRepository(listOf(rent))
        val useCase = useCase(payments)
        useCase(rentSms)

        val email = RawIncomingMessage("gm-9", IngestionSource.GMAIL, "alerts@hdfcbank.net", "Rs 20,000 debited", "UPI Ref 434512345678", millis(2026, 1, 2))
        assertEquals(ProcessResult.Duplicate, useCase(email))
        assertEquals(1, payments.getPending().size) // next month's only; not completed twice
    }

    @Test
    fun `unrelated debit is recorded without touching payments`() = runBlocking {
        val payments = FakeScheduledPaymentRepository(listOf(rent))
        val coffee = RawIncomingMessage("2", IngestionSource.SMS, "VM-HDFCBK", null, "Sent Rs.150.00 From HDFC Bank A/C *1234 To CAFE On 01/01/26 Ref 111111111111", millis(2026, 1, 1))
        assertTrue(useCase(payments)(coffee) is ProcessResult.Recorded)
        assertEquals(PaymentStatus.PENDING, payments.getById(1)!!.status)
    }

    @Test
    fun `two equal pending payments need review`() = runBlocking {
        val other = rent.copy(id = 2, title = "Maid salary")
        val payments = FakeScheduledPaymentRepository(listOf(rent, other))
        val anon = RawIncomingMessage("3", IngestionSource.SMS, "VM-HDFCBK", null, "Sent Rs.20000.00 From HDFC Bank A/C *1234 To XYZ On 01/01/26 Ref 222222222222", millis(2026, 1, 1))
        assertTrue(useCase(payments)(anon) is ProcessResult.NeedsReview)
    }

    @Test
    fun `otp is not a transaction`() = runBlocking {
        val otp = RawIncomingMessage("4", IngestionSource.SMS, "VM-HDFCBK", null, "123456 is your OTP", 0L)
        assertEquals(ProcessResult.NotATransaction, useCase(FakeScheduledPaymentRepository())(otp))
    }
}
