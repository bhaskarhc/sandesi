package com.bhc.sandesi.domain.gmail

/** Light information about an email, enough to decide whether it is worth downloading in full. */
data class GmailMessageMeta(
    val id: String,
    val from: String,
    val subject: String,
    val snippet: String,
    val receivedAtMillis: Long,
)

/** Result of asking Gmail "what changed since historyId X". */
sealed interface GmailHistoryResult {
    /** One page of changes. [nextPageToken] is non-null while more pages remain. */
    data class Page(
        val newMessageIds: List<String>,
        val nextPageToken: String?,
        val latestHistoryId: String,
    ) : GmailHistoryResult

    /** Gmail forgot that old historyId (HTTP 404); a fresh search is needed. */
    data object Expired : GmailHistoryResult
}

/**
 * Everything the sync logic needs from Gmail. The domain depends on this interface only; the
 * Retrofit/HTTP implementation lives in the app module. That keeps the tricky sync rules
 * (initial vs incremental vs expired history) testable with a fake and no network.
 */
interface GmailRemote {
    /** The mailbox's current history bookmark. */
    suspend fun currentHistoryId(): String

    /** Ids of messages matching a Gmail search [query], newest first. */
    suspend fun searchMessageIds(query: String): List<String>

    suspend fun historySince(startHistoryId: String, pageToken: String?): GmailHistoryResult

    suspend fun getMetadata(id: String): GmailMessageMeta

    /** Plain-text body of the message (HTML already converted). */
    suspend fun getBodyText(id: String): String
}
