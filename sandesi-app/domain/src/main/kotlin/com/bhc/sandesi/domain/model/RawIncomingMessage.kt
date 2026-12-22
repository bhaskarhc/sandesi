package com.bhc.sandesi.domain.model

/**
 * The hand-off contract between ingestion (SMS receiver, Gmail worker) and the parsing engine.
 * Every source converts its native format into this one shape, so the parser never needs
 * to know whether text came from SMS or email.
 *
 * A `data class` is Kotlin's way to declare a plain value holder: equals/hashCode/toString/copy
 * are generated automatically.
 */
data class RawIncomingMessage(
    /** Telephony SMS id or Gmail message id; unique within [source]. */
    val sourceId: String,
    val source: IngestionSource,
    /** e.g. "VM-HDFCBK" for SMS or "alerts@hdfcbank.net" for email. */
    val sender: String,
    /** Email subject; `null` for SMS (the `?` means "may be null"). */
    val subject: String?,
    /** Plain text. HTML must already be stripped for Gmail. */
    val body: String,
    val receivedAtMillis: Long,
)
