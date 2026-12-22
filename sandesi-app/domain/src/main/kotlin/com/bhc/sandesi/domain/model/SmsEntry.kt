package com.bhc.sandesi.domain.model

/** Direction of a stored SMS from the user's point of view. */
enum class SmsDirection { INCOMING, OUTGOING }

/** One SMS stored in the phone's message database. */
data class SmsEntry(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestampMillis: Long,
    val direction: SmsDirection,
    val isRead: Boolean,
)

/** One row of the inbox: the latest message of a thread plus counters. */
data class Conversation(
    val threadId: Long,
    val address: String,
    val snippet: String,
    val lastTimestampMillis: Long,
    val unreadCount: Int,
    val messageCount: Int,
)
