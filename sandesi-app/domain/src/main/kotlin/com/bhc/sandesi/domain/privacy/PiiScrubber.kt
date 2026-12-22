package com.bhc.sandesi.domain.privacy

/**
 * Removes personal data from text before it is written to any diagnostics (crash logs).
 * Sandesi handles bank messages, so error text could accidentally contain amounts, account numbers,
 * phone numbers, UPI ids or email addresses; all are replaced with placeholders.
 */
object PiiScrubber {
    private val email = Regex("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")
    private val upiId = Regex("[\\w.-]{2,}@[a-zA-Z]{2,}\\b")
    private val amount = Regex("(?i)(?:rs\\.?|inr|₹)\\s*[\\d,]+(?:\\.\\d+)?")
    private val longNumber = Regex("\\+?\\d[\\d\\s-]{5,}\\d") // phone numbers, account numbers, UTRs

    fun scrub(text: String): String =
        text.replace(email, "[email]")
            .replace(upiId, "[upi]")
            .replace(amount, "[amount]")
            .replace(longNumber, "[number]")
}
