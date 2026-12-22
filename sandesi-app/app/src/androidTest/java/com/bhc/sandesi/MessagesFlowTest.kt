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

/** The Messages tab and conversation screens, using the in-memory SMS fake. */
@HiltAndroidTest
class MessagesFlowTest : AppTestBase() {

    private fun incoming(id: Long, thread: Long, address: String, body: String, read: Boolean = false) =
        SmsEntry(id, thread, address, body, timestampMillis = 1_000L * id, direction = SmsDirection.INCOMING, isRead = read)

    @Test
    fun emptyInboxShowsFriendlyState() {
        waitForText("No messages yet")
        compose.onAllNodesWithText("Messages")[0].assertIsDisplayed() // screen header (the bottom-bar label is a second match)
    }

    @Test
    fun inboxListsConversationsWithUnreadBadges() {
        sms.seed(
            incoming(1, 1, "VM-HDFCBK", "Rs 500 debited"),
            incoming(2, 1, "VM-HDFCBK", "Rs 20000 debited"),
            incoming(3, 2, "+919800000000", "Dinner tomorrow?", read = true),
        )

        waitForText("VM-HDFCBK")
        compose.onNodeWithText("Rs 20000 debited").assertIsDisplayed() // latest message is the snippet
        compose.onNodeWithText("2").assertIsDisplayed() // unread badge on the bank thread
        compose.onNodeWithText("+919800000000").assertIsDisplayed()
        compose.onAllNodesWithText("No messages yet").assertCountEquals(0)
    }

    @Test
    fun openingAThreadShowsMessagesHidesTabsAndMarksItRead() {
        sms.seed(incoming(1, 1, "VM-HDFCBK", "Rs 500 debited"), incoming(2, 1, "VM-HDFCBK", "Rs 20000 debited"))
        waitForText("VM-HDFCBK")

        compose.onNodeWithText("VM-HDFCBK").performClick()

        waitForText("Rs 500 debited")
        compose.onNodeWithText("Rs 20000 debited").assertIsDisplayed()
        compose.onNodeWithTag("tab_inbox").assertDoesNotExist() // the bottom bar is hidden inside a conversation

        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("VM-HDFCBK")
        compose.onNodeWithTag("tab_inbox").assertIsDisplayed()
        compose.onAllNodesWithText("2").assertCountEquals(0) // unread badge cleared after reading
    }

    @Test
    fun replyIsSentAndAppearsInTheThread() {
        sms.seed(incoming(1, 1, "VM-HDFCBK", "Hello from the bank", read = true))
        waitForText("VM-HDFCBK")
        compose.onNodeWithText("VM-HDFCBK").performClick()
        waitForText("Hello from the bank")

        compose.onNodeWithText("Message").performTextInput("Thanks!")
        compose.onNodeWithContentDescription("Send").performClick()

        waitForText("Thanks!")
        assertEquals(listOf("VM-HDFCBK" to "Thanks!"), sms.sent)
    }

    @Test
    fun newMessageFormSendsToTheEnteredRecipient() {
        waitForText("No messages yet")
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
        waitForText("No messages yet")
        compose.onNodeWithContentDescription("New message").performClick()
        waitForText("Send")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Enter a recipient and a message.").assertIsDisplayed()
        assertEquals(emptyList<Pair<String, String>>(), sms.sent)
    }
}
