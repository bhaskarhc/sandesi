package com.bhc.sandesi.domain.banking

import com.bhc.sandesi.domain.model.AccountType
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.TransactionDirection
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** One bank account or card, built from its transactions. There is no accounts table: accounts are derived. */
data class AccountSummary(
    val key: String,
    val bankName: String,
    val type: AccountType,
    val last4: String?,
    /** Latest known balance, from the newest transaction that reported one. */
    val balancePaise: Long?,
    val monthSpentPaise: Long,
    val monthReceivedPaise: Long,
    val transactionCount: Int,
    val lastActivityMillis: Long,
) {
    /** "HDFC Bank ••1234" style label. */
    val displayName: String get() = if (last4 != null) "$bankName ••$last4" else bankName
}

/**
 * Groups transactions into accounts (bank + type + last 4 digits). Transactions with no bank cannot be
 * attributed to an account, so they are left out here but still counted in Insights.
 */
object AccountsBuilder {
    fun accountKey(tx: ParsedTransaction): String? {
        val bank = tx.bankName ?: return null
        return "$bank|${(tx.accountType ?: AccountType.ACCOUNT).name}|${tx.accountLast4.orEmpty()}"
    }

    fun build(transactions: List<ParsedTransaction>, nowMillis: Long, zone: ZoneId): List<AccountSummary> {
        val thisMonth = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zone))
        return transactions
            .filter { accountKey(it) != null }
            .groupBy { accountKey(it)!! }
            .map { (key, txs) ->
                val newest = txs.maxBy { it.occurredAtMillis }
                val inMonth = txs.filter { YearMonth.from(Instant.ofEpochMilli(it.occurredAtMillis).atZone(zone)) == thisMonth }
                AccountSummary(
                    key = key,
                    bankName = newest.bankName!!,
                    type = newest.accountType ?: AccountType.ACCOUNT,
                    last4 = newest.accountLast4,
                    balancePaise = txs.filter { it.balancePaise != null }.maxByOrNull { it.occurredAtMillis }?.balancePaise,
                    monthSpentPaise = inMonth.filter { it.direction == TransactionDirection.DEBIT }.sumOf { it.amountPaise },
                    monthReceivedPaise = inMonth.filter { it.direction == TransactionDirection.CREDIT }.sumOf { it.amountPaise },
                    transactionCount = txs.size,
                    lastActivityMillis = newest.occurredAtMillis,
                )
            }
            .sortedByDescending { it.lastActivityMillis }
    }

    /** The transactions of one account, newest first. */
    fun transactionsOf(key: String, transactions: List<ParsedTransaction>): List<ParsedTransaction> =
        transactions.filter { accountKey(it) == key }.sortedByDescending { it.occurredAtMillis }
}
