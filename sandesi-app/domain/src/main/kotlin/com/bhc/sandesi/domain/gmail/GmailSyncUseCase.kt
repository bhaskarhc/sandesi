package com.bhc.sandesi.domain.gmail

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.domain.usecase.ProcessResult
import kotlinx.coroutines.flow.first

/** What one sync run did. */
data class GmailSyncResult(
    val examined: Int,
    val downloaded: Int,
    val results: List<ProcessResult>,
)

/**
 * Keeps Sandesi up to date with Gmail using Gmail's "history" bookmark, so each run only looks at
 * mail that arrived since the last run instead of re-reading the mailbox.
 *
 * Three situations:
 *  1. First run (no bookmark): search the last 7 days for money-related mail, then save the bookmark.
 *  2. Normal run: ask Gmail what was added since the bookmark, process those, move the bookmark.
 *  3. Bookmark too old (Gmail answers 404/Expired): fall back to a 2-day search and take a new bookmark.
 *
 * The bookmark moves ONLY after processing succeeds, so a crash or network error means the next run
 * retries the same range. Re-processing is safe because duplicates are detected downstream.
 */
class GmailSyncUseCase(
    private val remote: GmailRemote,
    private val state: SyncStateStore,
    private val processMessage: ProcessIncomingMessageUseCase,
    private val maxMessagesPerRun: Int = 100,
) {
    suspend operator fun invoke(): GmailSyncResult {
        val bookmark = state.gmailHistoryId.first()
        return if (bookmark == null) fullSearch(INITIAL_QUERY) else incremental(bookmark)
    }

    private suspend fun fullSearch(query: String): GmailSyncResult {
        // Read the bookmark BEFORE searching: mail arriving meanwhile is then caught by the next run.
        val newBookmark = remote.currentHistoryId()
        val result = processIds(remote.searchMessageIds(query))
        state.setGmailHistoryId(newBookmark)
        return result
    }

    private suspend fun incremental(startHistoryId: String): GmailSyncResult {
        val ids = LinkedHashSet<String>() // keeps order, drops repeats across pages
        var latest = startHistoryId
        var pageToken: String? = null
        do {
            when (val page = remote.historySince(startHistoryId, pageToken)) {
                GmailHistoryResult.Expired -> return fullSearch(FALLBACK_QUERY)
                is GmailHistoryResult.Page -> {
                    ids += page.newMessageIds
                    latest = page.latestHistoryId
                    pageToken = page.nextPageToken
                }
            }
        } while (pageToken != null)

        val result = processIds(ids.toList())
        state.setGmailHistoryId(latest)
        return result
    }

    private suspend fun processIds(ids: List<String>): GmailSyncResult {
        val results = mutableListOf<ProcessResult>()
        var downloaded = 0
        val batch = ids.take(maxMessagesPerRun)
        for (id in batch) {
            val meta = remote.getMetadata(id)
            if (!GmailRelevanceFilter.isRelevant(meta)) continue // never download unrelated mail

            val body = try {
                remote.getBodyText(id)
            } catch (_: IllegalArgumentException) {
                continue // a message we cannot decode would block sync forever, so skip it
            }
            downloaded++
            results += processMessage(
                RawIncomingMessage(
                    sourceId = id,
                    source = IngestionSource.GMAIL,
                    sender = meta.from,
                    subject = meta.subject,
                    body = body,
                    receivedAtMillis = meta.receivedAtMillis,
                ),
            )
        }
        return GmailSyncResult(examined = batch.size, downloaded = downloaded, results = results)
    }

    companion object {
        const val INITIAL_QUERY = "(debited OR paid OR UPI OR receipt OR rent OR bill) newer_than:7d"
        const val FALLBACK_QUERY = "(debited OR paid OR UPI OR receipt OR rent OR bill) newer_than:2d"
    }
}
