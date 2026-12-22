package com.bhc.sandesi.ui.inbox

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.ui.common.formatRelativeTime
import com.bhc.sandesi.ui.components.Avatar
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.ScreenHeader
import com.bhc.sandesi.ui.health.SyncHealthBanner
import com.bhc.sandesi.ui.home.DefaultSmsBanner

/** The Messages tab: banners that need attention first, then one row per conversation. */
@Composable
fun InboxScreen(
    onOpenThread: (threadId: Long, address: String) -> Unit,
    onNewMessage: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val conversations by viewModel.conversations.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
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
            if (conversations.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Sms,
                    title = "No messages yet",
                    message = "Messages you send and receive will appear here. Bank messages that mention payments update your reminders automatically.",
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    // `items` creates rows lazily: only the visible ones are composed.
                    items(conversations, key = { it.threadId }) { conversation ->
                        ConversationRow(conversation, onClick = { onOpenThread(conversation.threadId, conversation.address) })
                    }
                }
            }
        }
    }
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
