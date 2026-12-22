package com.bhc.sandesi.domain.model

/**
 * A money movement extracted from one [RawIncomingMessage] by the parser.
 *
 * Money is stored as [amountPaise] (a whole number of paise, 100 paise = Rs 1) instead of
 * Double, because floating-point cannot represent amounts like 0.1 exactly.
 */
data class ParsedTransaction(
    val sourceId: String,
    val source: IngestionSource,
    val direction: TransactionDirection,
    val amountPaise: Long,
    /** Bank reference (UTR / RRN). `null` when the message has none. */
    val reference: String?,
    /** Who was paid / who paid, when the message names them. */
    val counterparty: String?,
    val occurredAtMillis: Long,
    // Banking details, filled in by TransactionEnricher. All optional so old data and simple rules still work.
    val bankName: String? = null,
    val accountType: AccountType? = null,
    /** Last four digits of the account or card, e.g. "1234". */
    val accountLast4: String? = null,
    /** Balance after this transaction, when the bank shares it. */
    val balancePaise: Long? = null,
    /** Spend category; only set for debits. */
    val category: SpendCategory? = null,
) {
    // `init` runs on construction: an invalid object can never exist.
    init {
        require(amountPaise > 0) { "amountPaise must be positive, was $amountPaise" }
    }
}
