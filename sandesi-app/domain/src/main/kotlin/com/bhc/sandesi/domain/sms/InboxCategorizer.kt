package com.bhc.sandesi.domain.sms

import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry

/** The inbox split into the four tabs, with unread counts for the tab badges. */
data class CategorizedInbox(
    val conversations: Map<SmsCategory, List<Conversation>>,
    val unread: Map<SmsCategory, Int>,
) {
    fun of(category: SmsCategory): List<Conversation> = conversations[category].orEmpty()
    fun unreadIn(category: SmsCategory): Int = unread[category] ?: 0
}

/**
 * Builds each tab's conversation list. A conversation (one sender) appears in every tab for which it has
 * at least one message: a bank thread shows up under Transactions AND OTP, and each row's preview is the
 * latest message OF THAT KIND, not just the latest overall.
 */
object InboxCategorizer {
    fun build(entries: List<SmsEntry>): CategorizedInbox {
        val byCategory = entries.groupBy { MessageClassifier.classify(it.address, it.body) }
        val conversations = SmsCategory.entries.associateWith { ConversationBuilder.build(byCategory[it].orEmpty()) }
        val unread = SmsCategory.entries.associateWith { category ->
            byCategory[category].orEmpty().count { it.direction == SmsDirection.INCOMING && !it.isRead }
        }
        return CategorizedInbox(conversations, unread)
    }
}

/** OTPs are useless after a short time; this finds the ones that can be cleaned up. */
object OtpCleanup {
    const val DEFAULT_MAX_AGE_MILLIS = 24L * 60 * 60 * 1000

    /** Ids of OTP messages older than [maxAgeMillis]. */
    fun expiredIds(entries: List<SmsEntry>, nowMillis: Long, maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS): List<Long> =
        entries
            .filter { MessageClassifier.classify(it.address, it.body) == SmsCategory.OTP && nowMillis - it.timestampMillis > maxAgeMillis }
            .map { it.id }
}
