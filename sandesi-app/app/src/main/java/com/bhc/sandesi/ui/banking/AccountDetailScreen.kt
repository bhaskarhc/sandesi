package com.bhc.sandesi.ui.banking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.TransactionDirection
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.HeroCard
import com.bhc.sandesi.ui.components.SectionLabel
import com.bhc.sandesi.util.formatRupees
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("dd MMM yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy")

/** One account's transactions, newest first, grouped by month (like a bank statement). */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in this Material3 version
@Composable
fun AccountDetailScreen(onBack: () -> Unit, viewModel: AccountDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val account = state.account
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(account?.displayName ?: "Account") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (account != null) {
                item {
                    HeroCard(
                        label = account.type.title.uppercase(),
                        value = account.balancePaise?.let { formatRupees(it) } ?: formatRupees(account.monthSpentPaise),
                        supporting = if (account.balancePaise != null) "Latest balance reported by the bank" else "Spent this month",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            if (state.transactions.isEmpty()) {
                item { EmptyState(Icons.Rounded.AccountBalance, "No transactions", "Transactions for this account will appear here.") }
            }
            // Group rows under a month heading; `groupBy` keeps the newest-first order.
            state.transactions.groupBy { monthLabel(it) }.forEach { (month, rows) ->
                item(key = "month-$month") { SectionLabel(month) }
                items(rows, key = { "${it.sourceId}-${it.occurredAtMillis}-${it.amountPaise}" }) { TransactionRow(it) }
            }
        }
    }
}

private fun monthLabel(tx: ParsedTransaction): String =
    Instant.ofEpochMilli(tx.occurredAtMillis).atZone(ZoneId.systemDefault()).format(monthFormat)

/** One transaction: who/what, category and date on the left; a signed, coloured amount on the right. */
@Composable
fun TransactionRow(tx: ParsedTransaction, modifier: Modifier = Modifier) {
    val credit = tx.direction == TransactionDirection.CREDIT
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(tx.counterparty ?: if (credit) "Money received" else "Payment", style = MaterialTheme.typography.titleSmall, maxLines = 1)
            val detail = listOfNotNull(tx.category?.title, Instant.ofEpochMilli(tx.occurredAtMillis).atZone(ZoneId.systemDefault()).format(dayFormat))
            Text(detail.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            (if (credit) "+" else "-") + formatRupees(tx.amountPaise),
            style = MaterialTheme.typography.titleSmall,
            // Credits use the tertiary (green) tone, debits the normal text colour: the sign is the real signal.
            color = if (credit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
