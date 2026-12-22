package com.bhc.sandesi.mms

import com.google.android.mms.pdu_alt.NotificationInd
import com.google.android.mms.pdu_alt.PduParser
import com.google.android.mms.pdu_alt.RetrieveConf

/** What an MMS "notification" tells us: where to download the real message from. */
data class MmsNotification(val transactionId: String, val contentLocation: String)

/** The readable content of a downloaded MMS. */
data class ParsedMms(
    val messageId: String?,
    val sender: String?,
    val subject: String?,
    val textParts: List<String>,
)

/**
 * Thin, safe wrapper over the open-source AOSP PDU parser (android-smsmms library).
 * MMS arrives in two steps: first a small *notification* PDU (m-notification-ind) saying "a message
 * is waiting at this URL", then, after the phone downloads it, the full *retrieve-conf* PDU with
 * sender, subject and parts. Both are binary formats (WAP/MMS encapsulation), which is why we use a
 * tested parser instead of writing our own. Malformed data returns `null` instead of crashing.
 */
object MmsPdus {

    fun parseNotification(data: ByteArray): MmsNotification? =
        runCatching {
            val pdu = PduParser(data, true).parse() as? NotificationInd ?: return null
            val location = pdu.contentLocation?.let { String(it, Charsets.UTF_8) }?.takeIf { it.isNotBlank() } ?: return null
            MmsNotification(transactionId = pdu.transactionId?.let { String(it, Charsets.UTF_8) }.orEmpty(), contentLocation = location)
        }.getOrNull()

    fun parseRetrieveConf(data: ByteArray): ParsedMms? =
        runCatching {
            val pdu = PduParser(data, true).parse() as? RetrieveConf ?: return null
            val body = pdu.body
            val texts = buildList {
                if (body != null) {
                    for (i in 0 until body.partsNum) {
                        val part = body.getPart(i)
                        val type = part.contentType?.let { String(it, Charsets.UTF_8) }.orEmpty()
                        // Only text parts can hold a payment confirmation; images etc. are ignored.
                        if (type.startsWith("text/plain", ignoreCase = true) && part.data != null) {
                            add(String(part.data, Charsets.UTF_8))
                        }
                    }
                }
            }
            ParsedMms(
                messageId = pdu.messageId?.let { String(it, Charsets.UTF_8) },
                sender = pdu.from?.string?.substringBefore("/TYPE="), // "+9198...../TYPE=PLMN" -> "+9198....."
                subject = pdu.subject?.string,
                textParts = texts,
            )
        }.getOrNull()
}
