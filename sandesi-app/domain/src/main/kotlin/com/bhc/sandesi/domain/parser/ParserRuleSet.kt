package com.bhc.sandesi.domain.parser

import com.bhc.sandesi.domain.model.TransactionDirection
import kotlinx.serialization.Serializable

/**
 * The shape of a rules JSON file. Rules are DATA, not code, so new bank formats can be
 * shipped by updating a JSON file (later via Remote Config) without a new app release.
 *
 * `@Serializable` tells the kotlinx-serialization compiler plugin to generate the code
 * that converts this class to and from JSON.
 */
@Serializable
data class ParserRuleSet(
    val version: Int,
    /** If any of these regexes match the message, it is skipped (OTPs, future debits, ...). */
    val ignorePatterns: List<String> = emptyList(),
    /** Fallback regex with a named group `reference`, used when a rule captures no reference. */
    val referencePattern: String? = null,
    /** Tried in order; the first rule that matches wins, so put specific rules before generic ones. */
    val rules: List<ParserRule>,
)

/**
 * One parsing rule. [bodyPattern] must contain the named group `amount`, and may contain
 * `reference` and `counterparty`. Named groups look like `(?<amount>[\d,]+)`.
 */
@Serializable
data class ParserRule(
    val id: String,
    /** Regex tested against the sender (e.g. "VM-HDFCBK"); `.*` means any sender. */
    val senderPattern: String = ".*",
    val direction: TransactionDirection,
    val bodyPattern: String,
)
