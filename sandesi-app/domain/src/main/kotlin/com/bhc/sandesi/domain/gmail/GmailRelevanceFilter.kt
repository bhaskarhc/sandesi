package com.bhc.sandesi.domain.gmail

/**
 * Cheap first-pass filter: only emails that look financial are downloaded in full.
 * This keeps traffic and battery low and, importantly, avoids reading mail that has nothing to do
 * with payments (privacy). Keywords are intentionally broad; the parser does the precise work.
 */
object GmailRelevanceFilter {
    private val keywords = Regex(
        "\\b(debited|credited|paid|payment|upi|receipt|invoice|rent|bill|statement|transaction|txn|emi|due)\\b|₹|\\brs\\.?\\s?\\d|\\binr\\b",
        RegexOption.IGNORE_CASE,
    )

    fun isRelevant(meta: GmailMessageMeta): Boolean =
        keywords.containsMatchIn(meta.subject) || keywords.containsMatchIn(meta.snippet)
}
