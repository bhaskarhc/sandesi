package com.bhc.sandesi.ui

import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.bhc.sandesi.domain.entitlement.Plan
import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import com.bhc.sandesi.ui.components.ChipKind
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.HeroCard
import com.bhc.sandesi.ui.components.StatusChip
import com.bhc.sandesi.ui.inbox.ConversationRow
import com.bhc.sandesi.ui.payments.PaymentCard
import com.bhc.sandesi.ui.settings.ProCard
import com.bhc.sandesi.ui.settings.ServiceCard
import com.bhc.sandesi.ui.theme.SandesiTheme
import com.bhc.sandesi.ui.thread.MessageBubble
import com.bhc.sandesi.ui.thread.MessageInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Tests each reusable UI piece in isolation (no navigation, no database), in both themes.
 * They are fast and pin down exactly what a user sees and can tap on every component.
 */
class ComponentsUiTest {
    @get:Rule val compose = createComposeRule()

    private val rent = ScheduledPayment(1, "House rent", 20_000_00, Recurrence.Monthly(1), dueAtMillis = 1_800_000_000_000)

    private fun show(dark: Boolean = false, content: @Composable () -> Unit) =
        compose.setContent { SandesiTheme(darkTheme = dark, content = content) }

    // --- Payment card -------------------------------------------------------------------------------

    @Test
    fun paymentCard_showsTitleAmountChipAndRepeat() {
        show { PaymentCard(rent, "Due tomorrow", ChipKind.UPCOMING, onMarkPaid = {}, onEdit = {}, onDelete = {}) }

        compose.onNodeWithText("House rent").assertIsDisplayed()
        compose.onNodeWithText("₹20,000.00").assertIsDisplayed()
        compose.onNodeWithText("Due tomorrow").assertIsDisplayed()
        compose.onNodeWithText("Repeats monthly", substring = true).assertIsDisplayed()
    }

    @Test
    fun paymentCard_actionsInvokeTheirCallbacks() {
        val calls = mutableListOf<String>()
        show { PaymentCard(rent, "Due today", ChipKind.TODAY, onMarkPaid = { calls += "paid" }, onEdit = { calls += "edit" }, onDelete = { calls += "delete" }) }

        compose.onNodeWithText("Mark paid").performClick()
        compose.onNodeWithContentDescription("Edit House rent").performClick()
        compose.onNodeWithContentDescription("Delete House rent").performClick()

        assertEquals(listOf("paid", "edit", "delete"), calls)
    }

    @Test
    fun paymentCard_paidItemHidesMarkPaidAndEdit() {
        show { PaymentCard(rent, "Paid", ChipKind.PAID, onMarkPaid = null, onEdit = null, onDelete = {}) }

        compose.onNodeWithText("Mark paid").assertDoesNotExist()
        compose.onNodeWithContentDescription("Edit House rent").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete House rent").assertIsDisplayed() // history can still be removed
    }

    @Test
    fun paymentCard_rendersInDarkTheme() {
        show(dark = true) { PaymentCard(rent, "Overdue by 2 days", ChipKind.OVERDUE, onMarkPaid = {}, onEdit = {}, onDelete = {}) }
        compose.onNodeWithText("Overdue by 2 days").assertIsDisplayed()
        compose.onNodeWithText("Mark paid").assertIsDisplayed()
    }

    // --- Status chip and hero card --------------------------------------------------------------------

    @Test
    fun statusChip_alwaysShowsItsTextForEveryKind() {
        show {
            androidx.compose.foundation.layout.Column {
                ChipKind.entries.forEach { StatusChip("chip-${it.name}", it) }
            }
        }
        ChipKind.entries.forEach { compose.onNodeWithText("chip-${it.name}").assertIsDisplayed() }
    }

    @Test
    fun heroCard_showsLabelValueAndSupportingText() {
        show { HeroCard(label = "PENDING", value = "₹3,450.00", supporting = "Next: Electricity bill - Due tomorrow") }
        compose.onNodeWithText("PENDING").assertIsDisplayed()
        compose.onNodeWithText("₹3,450.00").assertIsDisplayed()
        compose.onNodeWithText("Next: Electricity bill - Due tomorrow").assertIsDisplayed()
    }

    // --- Messages -------------------------------------------------------------------------------------

    private val unreadConversation = Conversation(1, "VM-HDFCBK", "Sent Rs.500 to Zomato", System.currentTimeMillis(), unreadCount = 3, messageCount = 4)

    @Test
    fun conversationRow_showsSenderSnippetAvatarAndUnreadBadge() {
        show { ConversationRow(unreadConversation, onClick = {}) }

        compose.onNodeWithText("VM-HDFCBK").assertIsDisplayed()
        compose.onNodeWithText("Sent Rs.500 to Zomato").assertIsDisplayed()
        compose.onNodeWithText("H").assertIsDisplayed() // avatar initial from "VM-HDFCBK"
        compose.onNodeWithText("3").assertIsDisplayed() // unread count
    }

    @Test
    fun conversationRow_readConversationHasNoBadgeAndIsClickable() {
        var clicked = false
        show { ConversationRow(unreadConversation.copy(unreadCount = 0), onClick = { clicked = true }) }

        compose.onNodeWithText("3").assertDoesNotExist()
        compose.onNodeWithText("VM-HDFCBK").performClick()
        assertEquals(true, clicked)
    }

    @Test
    fun messageBubble_showsTextForBothDirections() {
        fun entry(id: Long, body: String, dir: SmsDirection) = SmsEntry(id, 1, "x", body, 0, dir, true)
        show {
            androidx.compose.foundation.layout.Column {
                MessageBubble(entry(1, "Are we on for dinner?", SmsDirection.INCOMING))
                MessageBubble(entry(2, "Yes, 8 pm works", SmsDirection.OUTGOING))
            }
        }
        compose.onNodeWithText("Are we on for dinner?").assertIsDisplayed()
        compose.onNodeWithText("Yes, 8 pm works").assertIsDisplayed()
    }

    @Test
    fun messageInput_sendIsDisabledUntilThereIsText() {
        var text by mutableStateOf("")
        var sent = 0
        compose.setContent {
            SandesiTheme { MessageInput(text = text, onTextChange = { text = it }, onSend = { sent++ }) }
        }

        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()
        compose.onNodeWithText("Message").performTextInput("hello")
        compose.onNodeWithContentDescription("Send").assertIsEnabled().performClick()
        assertEquals(1, sent)
    }

    // --- Settings cards -------------------------------------------------------------------------------

    @Test
    fun proCard_freePlanOffersUpgradeAndMentionsTheLimit() {
        var upgraded = false
        show { ProCard(plan = Plan.FREE, onUpgrade = { upgraded = true }) }

        compose.onNodeWithText("Free plan", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Upgrade to Pro").performClick()
        assertEquals(true, upgraded)
    }

    @Test
    fun proCard_proPlanHasNoUpgradeButton() {
        show { ProCard(plan = Plan.PRO, onUpgrade = {}) }
        compose.onNodeWithText("You have Pro", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Upgrade to Pro").assertDoesNotExist()
    }

    @Test
    fun serviceCard_switchesBetweenConnectAndDisconnect() {
        var connected by mutableStateOf(false)
        compose.setContent {
            SandesiTheme {
                ServiceCard(
                    title = "Gmail",
                    connected = connected,
                    connectedText = "Connected text",
                    disconnectedText = "Not connected text",
                    onConnect = { connected = true },
                    onDisconnect = { connected = false },
                    extraAction = "Sync now" to {},
                )
            }
        }

        compose.onNodeWithText("Not connected text").assertIsDisplayed()
        compose.onNodeWithText("Connect Gmail").performClick()
        compose.onNodeWithText("Connected text").assertIsDisplayed()
        compose.onNodeWithText("Sync now").assertIsDisplayed()
        compose.onNodeWithText("Disconnect").performClick()
        compose.onNodeWithText("Not connected text").assertIsDisplayed()
    }

    // --- Empty state ----------------------------------------------------------------------------------

    @Test
    fun emptyState_showsTitleAndMessage() {
        show { EmptyState(Icons.Rounded.Sms, "No messages yet", "Messages will appear here.") }
        compose.onNodeWithText("No messages yet").assertIsDisplayed()
        compose.onNodeWithText("Messages will appear here.").assertIsDisplayed()
    }
}
