package com.bhc.sandesi.ui.banking

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.bhc.sandesi.ui.components.ScreenHeader
import com.bhc.sandesi.ui.payments.PaymentsScreen

/** The three sections of the Banking page. [title] is shown on the tab. */
enum class BankingTab(val title: String) {
    ACCOUNTS("Accounts"),
    BILLS("Bills"),
    INSIGHTS("Insights"),
}

/**
 * The Banking page: a header, three tabs and the selected tab's content.
 *  - Accounts: banks and cards found in your messages (tap one to see its transactions).
 *  - Bills: scheduled payments and reminders (the former "Payments" screen).
 *  - Insights: where the money went this month.
 * The selected tab survives rotation (`rememberSaveable`).
 */
@Composable
fun BankingScreen(
    onOpenAccount: (accountKey: String) -> Unit,
    onAddPayment: () -> Unit,
    onEditPayment: (paymentId: Long) -> Unit,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) } // index into BankingTab.entries
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        ScreenHeader("Banking")
        TabRow(
            selectedTabIndex = selected,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            BankingTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = selected == index,
                    onClick = { selected = index },
                    modifier = Modifier.testTag("banking_tab_${tab.name}"),
                    text = { Text(tab.title, style = MaterialTheme.typography.titleSmall) },
                )
            }
        }
        // Each tab gets its own composable, so only the visible one does any work.
        when (BankingTab.entries[selected]) {
            BankingTab.ACCOUNTS -> AccountsTab(onOpenAccount)
            BankingTab.BILLS -> PaymentsScreen(onAdd = onAddPayment, onEdit = onEditPayment)
            BankingTab.INSIGHTS -> InsightsTab()
        }
    }
}
