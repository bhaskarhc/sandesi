package com.bhc.sandesi

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** The Banking page: accounts built from bank SMS, account transactions, Bills, and Insights. */
@HiltAndroidTest
class BankingFlowTest : AppTestBase() {

    private fun bankSms(id: Long, body: String, sender: String = "VM-HDFCBK") =
        SmsEntry(id, id, sender, body, timestampMillis = System.currentTimeMillis() - id * 1_000, direction = SmsDirection.INCOMING, isRead = true)

    private fun openBankingTab(tab: String) {
        openTab("banking")
        compose.onNodeWithTag("banking_tab_$tab").performClick()
    }

    @Test
    fun emptyAccountsExplainWhereTheyComeFrom() {
        openBankingTab("ACCOUNTS")
        waitForText("No bank accounts yet")
    }

    @Test
    fun bankMessagesBecomeAnAccountWithTransactions() {
        sms.seed(
            bankSms(1, "Rs 450.00 debited from your HDFC Bank A/c XX1234 towards ZOMATO. Avl Bal Rs 12,000.00"),
            bankSms(2, "Rs 5,000.00 credited to your HDFC Bank A/c XX1234. Avl Bal Rs 17,000.00"),
        )
        openBankingTab("ACCOUNTS")

        waitForText("HDFC Bank ••1234") // imported automatically from the existing inbox

        compose.onNodeWithText("HDFC Bank ••1234").performClick()
        waitForText("ZOMATO")
        compose.onNodeWithText("-₹450.00").assertIsDisplayed()
        compose.onNodeWithText("+₹5,000.00").assertIsDisplayed()

        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("YOUR ACCOUNTS")
    }

    @Test
    fun insightsShowSpendByCategory() {
        sms.seed(bankSms(1, "Rs 450.00 debited from your HDFC Bank A/c XX1234 towards ZOMATO. Avl Bal Rs 12,000.00"))
        openBankingTab("INSIGHTS")

        waitForText("BY CATEGORY")
        waitForText("Food & dining")
        waitForText("TOP MERCHANTS")
    }

    @Test
    fun billsTabKeepsTheScheduledPaymentsScreen() {
        openBankingTab("BILLS")
        waitForText("No payments yet")
        compose.onNodeWithContentDescription("Add payment").assertIsDisplayed()
    }
}
