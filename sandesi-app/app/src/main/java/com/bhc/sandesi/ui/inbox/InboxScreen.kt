package com.bhc.sandesi.ui.inbox

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.ui.common.formatRelativeTime
import com.bhc.sandesi.ui.home.DefaultSmsBanner
import com.bhc.sandesi.ui.health.SyncHealthBanner

/** The main screen: default-app banner on top, then one row per conversation. */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3
@Composable
fun InboxScreen(
    onOpenThread: (threadId: Long, address: String) -> Unit,
    onNewMessage: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val conversations by viewModel.conversations.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sandesi") },
                actions = {
                    TextButton(onClick = onOpenPayments) { Text("Payments") }
                    TextButton(onClick = onOpenSettings) { Text("Settings") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewMessage) { Icon(Icons.Default.Add, contentDescription = "New message") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            DefaultSmsBanner()
            SyncHealthBanner(onFix = onOpenSettings)
            if (conversations.isEmpty()) {
                Text("No messages yet.", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
            } else {
                LazyColumn {
                    // `items` creates rows lazily: only the visible ones are composed.
                    items(conversations, key = { it.threadId }) { conversation ->
                        ConversationRow(conversation, onClick = { onOpenThread(conversation.threadId, conversation.address) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, onClick: () -> Unit) {
    val weight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(conversation.address, fontWeight = weight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatRelativeTime(conversation.lastTimestampMillis), style = MaterialTheme.typography.labelSmall)
        }
        Text(conversation.snippet, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = weight, style = MaterialTheme.typography.bodyMedium)
    }
}
