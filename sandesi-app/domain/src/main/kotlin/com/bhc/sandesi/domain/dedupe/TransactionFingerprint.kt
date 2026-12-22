package com.bhc.sandesi.domain.dedupe

import com.bhc.sandesi.domain.model.ParsedTransaction
import java.security.MessageDigest

/**
 * Computes a stable "identity" for a payment so the same payment seen twice (bank SMS + email)
 * is stored once.
 *
 * Rule: when the bank gave a reference (UTR/RRN), identity = direction + amount + reference,
 * because a UTR is unique and the SMS and email may arrive on different days.
 * With no reference we fall back to direction + amount + calendar day + counterparty.
 * The text is hashed (SHA-256) so the stored key is short and leaks nothing readable.
 */
object TransactionFingerprint {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun of(tx: ParsedTransaction): String {
        val reference = tx.reference?.trim()?.takeIf { it.isNotEmpty() }
        val key = if (reference != null) {
            "ref|${tx.direction}|${tx.amountPaise}|$reference"
        } else {
            val day = tx.occurredAtMillis / MILLIS_PER_DAY
            "noref|${tx.direction}|${tx.amountPaise}|$day|${tx.counterparty?.trim()?.lowercase().orEmpty()}"
        }
        return sha256Hex(key)
    }

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) } // each byte -> two hex characters
}
