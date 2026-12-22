package com.bhc.sandesi.ui.inbox

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.sms.SmsCategory
import com.bhc.sandesi.ui.common.formatRelativeTime
import com.bhc.sandesi.ui.components.Avatar
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.ScreenHeader
import com.bhc.sandesi.ui.health.SyncHealthBanner
import com.bhc.sandesi.ui.home.DefaultSmsBanner
import kotlinx.coroutines.launch

/**
 * The Messages screen: four swipeable tabs (Personal is the default), each with its own conversation list.
 * Tab titles carry unread counts so important things (a bank alert, a code) are noticed without opening each tab.
 */
@OptIn(ExperimentalFoundationApi::class) // HorizontalPager is still marked experimental in this Compose version
@Composable
fun InboxScreen(
    onOpenThread: (threadId: Long, address: String) -> Unit,
    onNewMessage: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val inbox by viewModel.inbox.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val categories = SmsCategory.entries
    val pagerState = rememberPagerState(initialPage = categories.indexOf(SmsCategory.PERSONAL)) { categories.size }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(notice) {
        notice?.let {
            snackbar.showSnackbar(it)
            viewModel.noticeShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewMessage,
                // The label inside the FAB is hidden from accessibility services by Material, so name the button explicitly.
                modifier = Modifier.semantics { contentDescription = "New message" },
                icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                text = { Text("New message") },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScreenHeader("Messages")
            DefaultSmsBanner()
            SyncHealthBanner(onFix = onOpenSettings)

            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                divider = {},
            ) {
                categories.forEachIndexed { index, category ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        modifier = Modifier.testTag("inbox_tab_${category.name}"),
                        text = { TabTitle(category.title, inbox.unreadIn(category)) },
                    )
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                val category = categories[page]
                CategoryList(
                    category = category,
                    conversations = inbox.of(category),
                    onOpenThread = onOpenThread,
                    onClearExpiredOtps = viewModel::clearExpiredOtps,
                )
            }
        }
    }
}

@Composable
private fun TabTitle(title: String, unread: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (unread > 0) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Text(
                    if (unread > 99) "99+" else "$unread",
                    Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

/** One tab's content: its conversations, or a friendly explanation when empty. */
@Composable
private fun CategoryList(
    category: SmsCategory,
    conversations: List<Conversation>,
    onOpenThread: (Long, String) -> Unit,
    onClearExpiredOtps: () -> Unit,
) {
    if (conversations.isEmpty()) {
        val (title, message) = emptyTextFor(category)
        EmptyState(icon = Icons.Rounded.Sms, title = title, message = message)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        if (category == SmsCategory.OTP) {
            item {
                TextButton(onClick = onClearExpiredOtps, Modifier.padding(horizontal = 12.dp)) { Text("Clear expired OTPs") }
            }
        }
        // `items` creates rows lazily: only the visible ones are composed.
        items(conversations, key = { it.threadId }) { conversation ->
            ConversationRow(conversation, onClick = { onOpenThread(conversation.threadId, conversation.address) })
        }
    }
}

private fun emptyTextFor(category: SmsCategory): Pair<String, String> =
    when (category) {
        SmsCategory.PERSONAL -> "No messages yet" to "Messages from friends and family will appear here."
        SmsCategory.PROMOTION -> "No spam or promotions" to "Offers, ads and other business messages are collected here, away from your personal chats."
        SmsCategory.TRANSACTION -> "No transactions yet" to "Bank, UPI and card alerts appear here and update your Banking page automatically."
        SmsCategory.OTP -> "No OTPs" to "Verification codes appear here. Expired ones can be cleared with one tap."
    }

/** One inbox row: avatar, sender, snippet, time and an unread badge. Stateless, so it is easy to test. */
@Composable
fun ConversationRow(conversation: Conversation, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val unread = conversation.unreadCount > 0
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(conversation.address)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    conversation.address,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatRelativeTime(conversation.lastTimestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    conversation.snippet,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (unread) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            "${conversation.unreadCount}",
                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}
