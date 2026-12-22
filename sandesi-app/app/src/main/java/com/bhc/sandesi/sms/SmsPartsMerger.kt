package com.bhc.sandesi.sms

/** One SMS fragment as delivered by Android: a long message arrives as several of these. */
data class SmsPart(val address: String, val body: String, val timestampMillis: Long)

/**
 * Joins the fragments of multipart SMS from the same sender into one message.
 * Pure Kotlin (no Android types) so it is covered by a fast JVM unit test.
 */
object SmsPartsMerger {
    // groupBy keeps first-seen order of senders; fragments of a sender are concatenated in order.
    fun merge(parts: List<SmsPart>): List<SmsPart> =
        parts.groupBy { it.address }.map { (address, fragments) ->
            SmsPart(address, fragments.joinToString("") { it.body }, fragments.first().timestampMillis)
        }
}
