package com.bhc.sandesi.domain.banking

import com.bhc.sandesi.domain.model.AccountType
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.TransactionDirection
import com.bhc.sandesi.domain.parser.AmountParser

/**
 * Adds banking details (bank, account/card, balance, category) to a parsed transaction.
 *
 * Kept separate from the money parser on purpose: the parser answers "how much, which way",
 * this answers "which account, what for". Each can then change on its own.
 */
object TransactionEnricher {
    // "A/c *1234", "a/c no. XX1234", "account ending 1234", "card ending 1234" -> last 4 digits.
    private val last4 = Regex("(?i)(?:a/c|acct?|account|card)(?:\\s+(?:no\\.?|number|ending|ending with|xx|x+))?\\s*[:*xX.\\- ]*(\\d{4})\\b")
    private val maskedDigits = Regex("(?i)(?:xx|\\*{1,})\\s*(\\d{4})\\b")
    // "Avl Bal Rs 12,345.67", "Available balance: INR 1,000"
    private val balance = Regex("(?i)(?:avl\\.?\\s*bal(?:ance)?|available\\s+bal(?:ance)?|bal(?:ance)?)\\W{0,4}(?:rs\\.?|inr|₹)?\\s*(?<amount>[\\d,]+(?:\\.\\d{1,2})?)")

    // Merchant after "towards/at/to/info": "debited ... towards ZOMATO.", "spent on card at AMAZON on 05-12".
    private val merchant = Regex(
        "(?i)\\b(?:towards|at|to|info[:\\-]?)\\s+(?<name>[A-Za-z][A-Za-z0-9 &'*.-]{2,28}?)(?=\\s*(?:[.,;]|\\bon\\b|\\bref\\b|\\bavl\\b|\\bbal\\b|\\bupi\\b|$))",
    )
    private val notMerchant = Regex("(?i)^(your|you|a/c|ac|account|card|the|bank|credit|debit|xx|\\d)")

    private fun findMerchant(text: String): String? =
        merchant.findAll(text).mapNotNull { it.groups["name"]?.value?.trim() }.firstOrNull { !notMerchant.containsMatchIn(it) }

    fun enrich(tx: ParsedTransaction, message: RawIncomingMessage, normalizedText: String): ParsedTransaction {
        val lower = normalizedText.lowercase()
        val type = when {
            lower.contains("credit card") || lower.contains("cc ") || lower.contains(" cc") -> AccountType.CREDIT_CARD
            lower.contains("debit card") -> AccountType.DEBIT_CARD
            else -> AccountType.ACCOUNT
        }
        val digits = last4.find(normalizedText)?.groupValues?.get(1) ?: maskedDigits.find(normalizedText)?.groupValues?.get(1)
        val bank = BankRegistry.find(message.sender, normalizedText)
        val counterparty = tx.counterparty ?: if (tx.direction == TransactionDirection.DEBIT) findMerchant(normalizedText) else null
        return tx.copy(
            counterparty = counterparty,
            bankName = bank,
            accountType = if (bank != null || digits != null) type else null,
            accountLast4 = digits,
            balancePaise = balance.find(normalizedText)?.groups?.get("amount")?.value?.let(AmountParser::toPaise),
            category = if (tx.direction == TransactionDirection.DEBIT) {
                SpendCategorizer.categorize(counterparty, normalizedText)
            } else {
                null
            },
        )
    }
}
