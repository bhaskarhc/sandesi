package com.bhc.sandesi.domain.parser

/**
 * Cleans message text so the parsing rules can be simple.
 *
 * Banks write money many ways ("Rs.500", "Rs 500", "INR 500", "₹500"). We rewrite all of them
 * to `Rs 500` and collapse whitespace, so each rule only needs to handle one spelling.
 * Pure function: same input always gives the same output, which makes it easy to test.
 */
object MessageNormalizer {
    // Matches a currency marker only when a digit follows, so words like "first" are untouched.
    private val currency = Regex("(?i)(?:\\brs\\.?|\\binr|₹)\\s*(?=\\d)")
    private val whitespace = Regex("\\s+")

    fun normalize(text: String): String =
        text.replace(currency, "Rs ").replace(whitespace, " ").trim()
}
