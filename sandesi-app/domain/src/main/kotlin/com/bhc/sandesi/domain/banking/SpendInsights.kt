package com.bhc.sandesi.domain.banking

import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.SpendCategory
import com.bhc.sandesi.domain.model.TransactionDirection
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** Spending for one month: totals, share per category and the biggest merchants. */
data class MonthlyInsights(
    val month: YearMonth,
    val spentPaise: Long,
    val receivedPaise: Long,
    val byCategory: List<CategorySpend>,
    val topMerchants: List<MerchantSpend>,
)

data class CategorySpend(val category: SpendCategory, val amountPaise: Long, val share: Float)

data class MerchantSpend(val name: String, val amountPaise: Long, val count: Int)

/** Pure calculation of the Insights tab, so it is fully unit-testable. */
object SpendInsights {
    fun forMonth(transactions: List<ParsedTransaction>, month: YearMonth, zone: ZoneId, topN: Int = 5): MonthlyInsights {
        val inMonth = transactions.filter { YearMonth.from(Instant.ofEpochMilli(it.occurredAtMillis).atZone(zone)) == month }
        val debits = inMonth.filter { it.direction == TransactionDirection.DEBIT }
        val spent = debits.sumOf { it.amountPaise }

        val byCategory = debits
            .groupBy { it.category ?: SpendCategory.OTHER }
            .map { (category, txs) ->
                val amount = txs.sumOf { it.amountPaise }
                CategorySpend(category, amount, if (spent == 0L) 0f else amount.toFloat() / spent)
            }
            .sortedByDescending { it.amountPaise }

        val merchants = debits
            .filter { !it.counterparty.isNullOrBlank() }
            .groupBy { it.counterparty!!.trim().lowercase() }
            .map { (_, txs) -> MerchantSpend(txs.first().counterparty!!.trim(), txs.sumOf { it.amountPaise }, txs.size) }
            .sortedByDescending { it.amountPaise }
            .take(topN)

        return MonthlyInsights(
            month = month,
            spentPaise = spent,
            receivedPaise = inMonth.filter { it.direction == TransactionDirection.CREDIT }.sumOf { it.amountPaise },
            byCategory = byCategory,
            topMerchants = merchants,
        )
    }
}
