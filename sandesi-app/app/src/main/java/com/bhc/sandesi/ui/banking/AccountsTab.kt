package com.bhc.sandesi.ui.banking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.banking.AccountSummary
import com.bhc.sandesi.domain.model.AccountType
import com.bhc.sandesi.ui.components.Avatar
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.HeroCard
import com.bhc.sandesi.ui.components.SandesiCard
import com.bhc.sandesi.ui.components.SectionLabel
import com.bhc.sandesi.util.formatRupees

/** The Accounts tab: a monthly summary and one card per bank account or card found in the messages. */
@Composable
fun AccountsTab(onOpenAccount: (String) -> Unit, viewModel: BankingViewModel = hiltViewModel()) {
    val state by viewModel.accounts.collectAsState()
    val importing by viewModel.importing.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(notice) {
        notice?.let {
            snackbar.showSnackbar(it)
            viewModel.noticeShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0), // the Banking screen handles the status bar
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.accounts.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.AccountBalance,
                        title = "No bank accounts yet",
                        message = "Bank and card alerts in your messages are grouped into accounts here. New alerts appear automatically.",
                    )
                }
            } else {
                item {
                    HeroCard(
                        label = "SPENT THIS MONTH",
                        value = formatRupees(state.monthSpentPaise),
                        supporting = "Received ${formatRupees(state.monthReceivedPaise)} across ${state.accounts.size} accounts",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item { SectionLabel("YOUR ACCOUNTS") }
                items(state.accounts, key = { it.key }) { account ->
                    AccountCard(account, onClick = { onOpenAccount(account.key) }, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            item {
                TextButton(
                    onClick = { viewModel.importFromMessages() },
                    enabled = !importing,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) { Text(if (importing) "Importing..." else "Import from messages") }
            }
        }
    }
}

/** One account: bank avatar, name with last digits, type, balance (if the bank shared it) and this month's spend. */
@Composable
fun AccountCard(account: AccountSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SandesiCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Avatar(account.bankName)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(account.displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    account.type.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Spent ${formatRupees(account.monthSpentPaise)} this month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Cards do not report a "balance" the same way accounts do, so only accounts show one.
            if (account.balancePaise != null && account.type == AccountType.ACCOUNT) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatRupees(account.balancePaise!!), style = MaterialTheme.typography.titleMedium)
                    Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
