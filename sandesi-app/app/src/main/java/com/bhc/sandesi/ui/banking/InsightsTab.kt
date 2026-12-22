package com.bhc.sandesi.ui.banking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.banking.CategorySpend
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.HeroCard
import com.bhc.sandesi.ui.components.SandesiCard
import com.bhc.sandesi.ui.components.SectionLabel
import com.bhc.sandesi.util.formatRupees
import java.time.format.DateTimeFormatter

private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy")

/** The Insights tab: month picker, total spent, share per category as bars, and the top merchants. */
@Composable
fun InsightsTab(viewModel: BankingViewModel = hiltViewModel()) {
    val insights by viewModel.insights.collectAsState()
    val month by viewModel.month.collectAsState()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::previousMonth) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                Text(
                    month.format(monthTitle),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton(onClick = viewModel::nextMonth) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
            }
        }
        if (insights.spentPaise == 0L && insights.receivedPaise == 0L) {
            item {
                EmptyState(Icons.Rounded.Insights, "Nothing this month", "Spending from your bank alerts is summarised here by category and merchant.")
            }
            return@LazyColumn
        }
        item {
            HeroCard(
                label = "SPENT",
                value = formatRupees(insights.spentPaise),
                supporting = "Received ${formatRupees(insights.receivedPaise)}",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (insights.byCategory.isNotEmpty()) {
            item { SectionLabel("BY CATEGORY") }
            item {
                SandesiCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        insights.byCategory.forEach { CategoryBar(it) }
                    }
                }
            }
        }
        if (insights.topMerchants.isNotEmpty()) {
            item { SectionLabel("TOP MERCHANTS") }
            item {
                SandesiCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        insights.topMerchants.forEach { merchant ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${merchant.name}" + if (merchant.count > 1) " (${merchant.count})" else "",
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                )
                                Text(formatRupees(merchant.amountPaise), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        item { Box(Modifier.height(24.dp)) }
    }
}

/** A labelled horizontal bar whose filled part is the category's share of the month's spending. */
@Composable
private fun CategoryBar(item: CategorySpend) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.category.title, style = MaterialTheme.typography.bodyMedium)
            Text("${formatRupees(item.amountPaise)}  ${(item.share * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            // fillMaxWidth(fraction) makes the inner box that fraction as wide as the track.
            Box(
                Modifier.fillMaxWidth(item.share.coerceIn(0.02f, 1f)).height(8.dp)
                    .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
