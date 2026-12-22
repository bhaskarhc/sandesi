package com.bhc.sandesi

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.bhc.sandesi.domain.entitlement.FREE_PENDING_PAYMENT_LIMIT
import com.bhc.sandesi.domain.entitlement.Plan
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.ProcessResult
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Payments tab driven like a user would: add, validate, pay, edit, delete, plan limits, and the SMS scenario. */
@HiltAndroidTest
class PaymentsFlowTest : AppTestBase() {

    @Test
    fun emptyPaymentsShowFriendlyStateThenAddedPaymentAppears() {
        openTab("payments")
        waitForText("No payments yet")

        addPaymentThroughForm("Electricity bill", "3450")

        compose.onNodeWithText("Electricity bill").assertIsDisplayed()
        compose.onNodeWithText("Due tomorrow").assertIsDisplayed()
        compose.onNodeWithText("Next: Electricity bill - Due tomorrow").assertIsDisplayed() // hero summary
        compose.onAllNodesWithText("₹3,450.00")[0].assertIsDisplayed() // hero total (and the card amount)
        compose.onAllNodesWithText("No payments yet").assertCountEquals(0)
        assertEquals(1, reminders.scheduled.size) // a reminder was armed for the new payment
    }

    @Test
    fun formRejectsMissingTitleAndInvalidAmount() {
        openAddPaymentForm()

        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Enter a title.").assertIsDisplayed()

        compose.onNodeWithText("Title (e.g. House rent)").performTextReplacement("Rent")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Enter a valid amount.").assertIsDisplayed()
    }

    @Test
    fun markPaidMovesToPaidAndSchedulesNextMonth() {
        addPaymentThroughForm("Electricity bill", "3450") // monthly by default

        compose.onNodeWithText("Mark paid").performClick()
        waitForText("PAID")

        compose.onAllNodesWithText("Electricity bill").assertCountEquals(2) // paid history + next month's payment
        compose.onNodeWithText("Paid").assertIsDisplayed()
        assertEquals(1, reminders.scheduled.size) // only next month's reminder remains armed
    }

    @Test
    fun editChangesTheAmount() {
        addPaymentThroughForm("Electricity bill", "3450")

        compose.onNodeWithContentDescription("Edit Electricity bill").performClick()
        waitForText("Edit payment")
        compose.onNodeWithText("Amount in rupees").performTextReplacement("5000")
        compose.onNodeWithText("Save").performClick()

        waitForText("UPCOMING")
        compose.onAllNodesWithText("₹5,000.00")[0].assertIsDisplayed()
        compose.onAllNodesWithText("₹3,450.00").assertCountEquals(0)
    }

    @Test
    fun deleteAsksForConfirmationAndCanBeCancelled() {
        addPaymentThroughForm("Electricity bill", "3450")

        compose.onNodeWithContentDescription("Delete Electricity bill").performClick()
        compose.onNodeWithText("Delete payment?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Electricity bill").assertIsDisplayed() // still there

        compose.onNodeWithContentDescription("Delete Electricity bill").performClick()
        compose.onNodeWithText("Delete").performClick()
        waitForText("No payments yet")
        assertTrue(reminders.scheduled.isEmpty()) // its reminder was cancelled
    }

    @Test
    fun freePlanBlocksTheSixthPendingPayment() {
        entitlements.state.value = Plan.FREE
        runBlocking {
            repeat(FREE_PENDING_PAYMENT_LIMIT) {
                payments.save(ScheduledPayment(0, "Bill $it", 100_00, Recurrence.Once, System.currentTimeMillis() + 86_400_000L * (it + 2)))
            }
        }

        openAddPaymentForm()
        compose.onNodeWithText("Title (e.g. House rent)").performTextReplacement("One too many")
        compose.onNodeWithText("Amount in rupees").performTextReplacement("100")
        compose.onNodeWithText("Save").performClick()

        waitForText("The free plan allows $FREE_PENDING_PAYMENT_LIMIT pending payments", timeoutMs = 5_000)
        assertEquals(FREE_PENDING_PAYMENT_LIMIT, runBlocking { payments.getPending().size }) // nothing was added
    }

    /** The product's headline promise, end to end: schedule rent, a confirmation SMS arrives, the reminder completes itself. */
    @Test
    fun confirmationSmsAutoCompletesRentAndRollsToNextMonth() {
        addPaymentThroughForm("House rent", "20000")

        val sms = RawIncomingMessage(
            sourceId = "sms-1",
            source = IngestionSource.SMS,
            sender = "VM-HDFCBK",
            subject = null,
            body = "Sent Rs.20000.00 From HDFC Bank A/C *1234 To RAJESH HOUSE On 22/12/26 Ref 123123123123",
            receivedAtMillis = System.currentTimeMillis(),
        )
        val first = runBlocking { processMessage(sms) }
        assertTrue("expected the SMS to complete the rent reminder, got $first", first is ProcessResult.AutoCompleted)

        waitForText("PAID")
        compose.onAllNodesWithText("House rent").assertCountEquals(2) // paid one + next month's
        compose.onNodeWithText("Paid").assertIsDisplayed()
        val statuses = runBlocking { payments.observeAllOnce().map { it.status } }
        assertTrue(PaymentStatus.PAID in statuses && PaymentStatus.PENDING in statuses)

        // The same payment reported again (e.g. by the bank's email) must not complete anything twice.
        val second = runBlocking { processMessage(sms.copy(sourceId = "email-1", source = IngestionSource.GMAIL)) }
        assertEquals(ProcessResult.Duplicate, second)
    }
}

private suspend fun ScheduledPaymentRepository.observeAllOnce(): List<ScheduledPayment> = observeAll().first()
