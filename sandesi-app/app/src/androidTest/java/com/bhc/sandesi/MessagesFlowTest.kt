package com.bhc.sandesi

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Messages screen: four category tabs, conversations, replying and composing, using the in-memory SMS fake. */
@HiltAndroidTest
class MessagesFlowTest : AppTestBase() {

    private fun incoming(id: Long, thread: Long, address: String, body: String, read: Boolean = false, at: Long = 1_000L * id) =
        SmsEntry(id, thread, address, body, timestampMillis = at, direction = SmsDirection.INCOMING, isRead = read)

    private fun openMessagesTab(category: String) {
        compose.onNodeWithTag("inbox_tab_$category").performClick()
    }

    /** Pager pages next to the visible one may stay composed but unplaced, so ask whether a node is really displayed. */
    private fun assertNotOnScreen(text: String) {
        compose.waitForIdle()
        val matches = compose.onAllNodesWithText(text, substring = true)
        for (i in 0 until matches.fetchSemanticsNodes().size) {
            val shown = runCatching { matches[i].assertIsDisplayed() }.isSuccess
            check(!shown) { "'$text' is visible on this tab" }
        }
    }

    private val friend = incoming(1, 1, "+919812345678", "Dinner tomorrow?")
    private val bankTxn = incoming(2, 2, "VM-HDFCBK", "Sent Rs.500.00 From HDFC Bank A/C *1234 To ZOMATO Ref 123456789012")
    private val bankOtp = incoming(3, 2, "VM-HDFCBK", "998877 is your OTP for login. Do not share.")
    private val promo = incoming(4, 3, "AX-MYNTRA", "Flat 50% off today only. Shop now https://myntr.in/abc")

    @Test
    fun emptyInboxShowsFriendlyStateInPersonalTab() {
        waitForText("Messages from friends and family will appear here")
        compose.onAllNodesWithText("Messages")[0].assertIsDisplayed() // screen header (the bottom-bar label is a second match)
    }

    @Test
    fun personalIsTheDefaultTabAndHidesBusinessMessages() {
        sms.seed(friend, bankTxn, bankOtp, promo)

        waitForText("Dinner tomorrow?")
        compose.onNodeWithText("+919812345678").assertIsDisplayed()
        compose.onAllNodesWithText("VM-HDFCBK").assertCountEquals(0)
        compose.onAllNodesWithText("AX-MYNTRA").assertCountEquals(0)
    }

    @Test
    fun eachTabShowsOnlyItsOwnKindOfMessage() {
        sms.seed(friend, bankTxn, bankOtp, promo)
        waitForText("Dinner tomorrow?")

        openMessagesTab("TRANSACTION")
        waitForText("Sent Rs.500.00")
        assertNotOnScreen("998877 is your OTP") // the OTP lives in its own tab

        openMessagesTab("OTP")
        waitForText("998877 is your OTP")
        compose.onAllNodesWithText("Sent Rs.500.00", substring = true).assertCountEquals(0)

        openMessagesTab("PROMOTION")
        waitForText("Flat 50% off")
        compose.onNodeWithText("AX-MYNTRA").assertIsDisplayed()
    }

    @Test
    fun tabTitlesShowUnreadCounts() {
        sms.seed(friend, bankTxn, bankOtp, promo.copy(isRead = true))
        waitForText("Dinner tomorrow?")

        // Personal: 1 unread; Transactions: 1; OTP: 1; promotions all read, so no badge. Each badge is a "1".
        compose.onAllNodesWithText("1").assertCountEquals(3 + 1) // three tab badges + the unread badge on the visible Personal row
    }

    @Test
    fun clearExpiredOtpsRemovesOnlyOldCodes() {
        val oldOtp = incoming(5, 4, "VM-SBIOTP", "111222 is your OTP", at = 1_000L) // far in the past
        sms.seed(oldOtp, bankOtp.copy(timestampMillis = System.currentTimeMillis()))
        waitForText("Messages")
        openMessagesTab("OTP")
        waitForText("111222 is your OTP")

        compose.onNodeWithText("Clear expired OTPs").performClick()

        waitForText("Cleared 1 expired OTP")
        waitUntilGone("111222 is your OTP")
        compose.onNodeWithText("998877 is your OTP", substring = true).assertIsDisplayed() // the fresh one stays
    }

    @Test
    fun openingAThreadShowsMessagesHidesTabsAndMarksItRead() {
        sms.seed(incoming(1, 1, "+919812345678", "Dinner tomorrow?"), incoming(2, 1, "+919812345678", "Or lunch?"))
        waitForText("+919812345678")

        compose.onNodeWithText("+919812345678").performClick()

        waitForText("Dinner tomorrow?")
        compose.onNodeWithText("Or lunch?").assertIsDisplayed()
        compose.onNodeWithTag("tab_inbox").assertDoesNotExist() // the bottom bar is hidden inside a conversation

        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("+919812345678")
        compose.onNodeWithTag("tab_inbox").assertIsDisplayed()
        compose.onAllNodesWithText("2").assertCountEquals(0) // unread badges cleared after reading
    }

    @Test
    fun replyIsSentAndAppearsInTheThread() {
        sms.seed(incoming(1, 1, "+919812345678", "Hello there", read = true))
        waitForText("+919812345678")
        compose.onNodeWithText("+919812345678").performClick()
        waitForText("Hello there")

        compose.onNodeWithText("Message").performTextInput("Thanks!")
        compose.onNodeWithContentDescription("Send").performClick()

        waitForText("Thanks!")
        assertEquals(listOf("+919812345678" to "Thanks!"), sms.sent)
    }

    @Test
    fun newMessageFormSendsToTheEnteredRecipient() {
        waitForText("Messages from friends and family")
        compose.onNodeWithContentDescription("New message").performClick()
        waitForText("Send") // the form is open once its Send button exists

        compose.onNodeWithText("To").performTextInput("+919811122233")
        compose.onNodeWithText("Message").performTextInput("Running late")
        compose.onNodeWithText("Send").performClick()

        compose.waitUntil(5_000) { sms.sent.isNotEmpty() }
        assertEquals(listOf("+919811122233" to "Running late"), sms.sent)
        waitForText("Running late") // back on the inbox, which now has the new conversation
    }

    @Test
    fun newMessageFormValidatesInput() {
        waitForText("Messages from friends and family")
        compose.onNodeWithContentDescription("New message").performClick()
        waitForText("Send")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Enter a recipient and a message.").assertIsDisplayed()
        assertEquals(emptyList<Pair<String, String>>(), sms.sent)
    }
}
