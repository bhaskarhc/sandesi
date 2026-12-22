package com.bhc.sandesi.domain.mms

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.RawIncomingMessage

/**
 * Converts the readable parts of a downloaded MMS into the common [RawIncomingMessage] so it can
 * flow through the same parse -> dedupe -> match pipeline as SMS. Images and other attachments are
 * ignored: only text can contain a payment confirmation.
 */
object MmsMessageMapper {
    /** Returns `null` when the MMS has no text at all (e.g. only a photo). */
    fun toRaw(
        id: String,
        sender: String?,
        subject: String?,
        textParts: List<String>,
        receivedAtMillis: Long,
    ): RawIncomingMessage? {
        val body = textParts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        val cleanSubject = subject?.trim()?.takeIf { it.isNotEmpty() }
        if (body.isEmpty() && cleanSubject == null) return null

        return RawIncomingMessage(
            sourceId = id,
            source = IngestionSource.MMS,
            sender = sender?.trim()?.takeIf { it.isNotEmpty() } ?: "unknown",
            subject = cleanSubject,
            body = body,
            receivedAtMillis = receivedAtMillis,
        )
    }
}
