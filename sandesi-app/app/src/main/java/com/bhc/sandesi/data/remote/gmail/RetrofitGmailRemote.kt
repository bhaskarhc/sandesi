package com.bhc.sandesi.data.remote.gmail

import com.bhc.sandesi.domain.gmail.GmailBodyExtractor
import com.bhc.sandesi.domain.gmail.GmailHistoryResult
import com.bhc.sandesi.domain.gmail.GmailMessageMeta
import com.bhc.sandesi.domain.gmail.GmailRemote
import com.bhc.sandesi.domain.gmail.MimePart
import javax.inject.Inject
import retrofit2.HttpException

/** [GmailRemote] backed by the Gmail REST API: calls [GmailApiService] and converts DTOs to domain types. */
class RetrofitGmailRemote @Inject constructor(
    private val api: GmailApiService,
) : GmailRemote {

    override suspend fun currentHistoryId(): String = api.profile().historyId

    override suspend fun searchMessageIds(query: String): List<String> =
        api.listMessages(query).messages.map { it.id }

    override suspend fun historySince(startHistoryId: String, pageToken: String?): GmailHistoryResult =
        try {
            val response = api.history(startHistoryId, pageToken)
            GmailHistoryResult.Page(
                newMessageIds = response.history.flatMap { record -> record.messagesAdded.map { it.message.id } },
                nextPageToken = response.nextPageToken,
                latestHistoryId = response.historyId ?: startHistoryId,
            )
        } catch (e: HttpException) {
            // Gmail answers 404 when the bookmark is too old: the sync logic then does a fresh search.
            if (e.code() == HTTP_NOT_FOUND) GmailHistoryResult.Expired else throw e
        }

    override suspend fun getMetadata(id: String): GmailMessageMeta {
        val message = api.message(id, format = "metadata", metadataHeaders = listOf("From", "Subject"))
        val headers = message.payload?.headers.orEmpty()
        fun header(name: String) = headers.firstOrNull { it.name.equals(name, ignoreCase = true) }?.value.orEmpty()
        return GmailMessageMeta(
            id = id,
            from = header("From"),
            subject = header("Subject"),
            snippet = message.snippet.orEmpty(),
            receivedAtMillis = message.internalDate?.toLongOrNull() ?: System.currentTimeMillis(),
        )
    }

    override suspend fun getBodyText(id: String): String {
        val message = api.message(id, format = "full")
        val text = message.payload?.toMimePart()?.let(GmailBodyExtractor::extract).orEmpty()
        return text.ifBlank { message.snippet.orEmpty() } // some mails have no text part; the snippet is a usable fallback
    }

    private fun PayloadDto.toMimePart(): MimePart =
        MimePart(mimeType, body?.data, parts.map { it.toMimePart() })

    private companion object {
        const val HTTP_NOT_FOUND = 404
    }
}
