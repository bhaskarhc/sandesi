package com.bhc.sandesi.domain.sms

import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry

/**
 * Turns a flat list of SMS into inbox rows (one per thread, newest first).
 * Pure function so grouping rules are unit-tested without a phone.
 */
object ConversationBuilder {
    fun build(entries: List<SmsEntry>): List<Conversation> =
        entries.groupBy { it.threadId }
            .map { (threadId, messages) ->
                val latest = messages.maxBy { it.timestampMillis }
                Conversation(
                    threadId = threadId,
                    address = latest.address,
                    snippet = latest.body,
                    lastTimestampMillis = latest.timestampMillis,
                    unreadCount = messages.count { it.direction == SmsDirection.INCOMING && !it.isRead },
                    messageCount = messages.size,
                )
            }
            .sortedByDescending { it.lastTimestampMillis }
}
