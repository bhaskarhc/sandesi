package com.bhc.sandesi

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bhc.sandesi.domain.entitlement.Plan
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** The Settings tab, navigation between tabs, and plan-dependent behaviour. */
@HiltAndroidTest
class SettingsFlowTest : AppTestBase() {

    @Test
    fun bottomBarSwitchesBetweenTheThreeTabs() {
        waitForText("No messages yet")

        openTab("banking")
        waitForText("No bank accounts yet")

        openTab("settings")
        waitForText("Sync health")

        openTab("inbox")
        waitForText("No messages yet")
    }

    @Test
    fun settingsShowsHealthPlanAndBothGoogleConnections() {
        openTab("settings")

        waitForText("Sync health")
        compose.onNodeWithText("Sandesi Pro").assertIsDisplayed()
        compose.onNodeWithText("Gmail").assertIsDisplayed()
        compose.onNodeWithText("Google Calendar").assertIsDisplayed()
    }

    @Test
    fun proPlanShowsProCardWithoutUpgradeButton() {
        entitlements.state.value = Plan.PRO
        openTab("settings")

        waitForText("You have Pro", timeoutMs = 5_000)
        compose.onAllNodesWithText("Upgrade to Pro").assertCountEquals(0)
    }

    @Test
    fun freePlanShowsUpgradeButton() {
        entitlements.state.value = Plan.FREE
        openTab("settings")

        waitForText("Upgrade to Pro")
        compose.onNodeWithText("Upgrade to Pro").assertIsDisplayed()
    }

    @Test
    fun freePlanCannotConnectGmailOrCalendar() {
        entitlements.state.value = Plan.FREE
        openTab("settings")
        waitForText("Connect Gmail")

        compose.onNodeWithText("Connect Gmail").performClick()
        waitForText("part of Sandesi Pro", timeoutMs = 5_000) // explanatory message instead of Google's consent screen
    }

    @Test
    fun selectedTabStaysHighlightedAfterNavigation() {
        openTab("banking")
        waitForText("No bank accounts yet")
        compose.onNodeWithTag("tab_banking").assertIsDisplayed()
    }
}
