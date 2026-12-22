package com.bhc.sandesi

import android.Manifest
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToLog
import androidx.test.rule.GrantPermissionRule
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.testing.FakeEntitlementStore
import com.bhc.sandesi.testing.FakeSmsRepository
import com.bhc.sandesi.testing.RecordingReminderScheduler
import dagger.hilt.android.testing.HiltAndroidRule
import javax.inject.Inject
import org.junit.Before
import org.junit.Rule

/**
 * Shared setup for end-to-end UI tests: launches the REAL MainActivity with Hilt, backed by an in-memory
 * database and fakes (see di/TestModules.kt). Each test gets a fresh, empty app.
 *
 * Rule order matters: Hilt first (builds the dependency graph), then permissions, then the activity.
 */
abstract class AppTestBase {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)

    // Without this the notification permission dialog would pop up on top of the app and block every tap.
    @get:Rule(order = 1) val permissions: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 2) val compose: AndroidComposeTestRule<*, MainActivity> = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var sms: FakeSmsRepository
    @Inject lateinit var entitlements: FakeEntitlementStore
    @Inject lateinit var reminders: RecordingReminderScheduler
    @Inject lateinit var payments: ScheduledPaymentRepository
    @Inject lateinit var processMessage: ProcessIncomingMessageUseCase

    @Before
    fun injectTestDependencies() = hilt.inject()

    /** Taps a bottom-bar tab: "inbox", "banking" or "settings". */
    protected fun openTab(route: String) {
        compose.onNodeWithTag("tab_$route").performClick()
    }

    /** Compose animates and loads asynchronously, so wait (up to a few seconds) for text instead of asserting instantly. */
    protected fun waitForText(text: String, timeoutMs: Long = 5_000) {
        // substring = true: many messages are sentences, and we only care that the key phrase appears.
        try {
            compose.waitUntil(timeoutMs) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
        } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
            // On failure, print what IS on screen: far quicker to diagnose than a bare timeout.
            compose.onRoot(useUnmergedTree = true).printToLog("SANDESI_TREE")
            throw e
        }
    }

    protected fun waitUntilGone(text: String, timeoutMs: Long = 5_000) {
        compose.waitUntil(timeoutMs) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty() }
    }

    /** Banking tab -> its Bills section (where scheduled payments live). */
    protected fun openBills() {
        openTab("banking")
        compose.onNodeWithTag("banking_tab_BILLS").performClick()
    }

    /** Banking -> Bills -> Add payment button -> the empty form. */
    protected fun openAddPaymentForm() {
        openBills()
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Add payment").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Add payment").performClick()
        waitForText("Title (e.g. House rent)")
    }

    /** Uses the real form: Banking -> Bills -> Add payment -> fill -> Save. Due date keeps its default (tomorrow). */
    protected fun addPaymentThroughForm(title: String, amountRupees: String) {
        openAddPaymentForm()
        compose.onNodeWithText("Title (e.g. House rent)").performTextInput(title)
        compose.onNodeWithText("Amount in rupees").performTextInput(amountRupees)
        compose.onNodeWithText("Save").performClick()
        waitForText("UPCOMING")
    }
}
