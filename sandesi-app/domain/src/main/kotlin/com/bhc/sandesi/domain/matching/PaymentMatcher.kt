package com.bhc.sandesi.domain.matching

import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.model.TransactionDirection

/**
 * Decides which pending payment (if any) a debit settles.
 *
 * A payment is a candidate when: it is PENDING, the amount is identical, and the debit happened
 * inside the window around its due date (a bit early or late is normal).
 * If several candidates remain we use the payee name as a tie-breaker (e.g. counterparty
 * "RAJESH HOUSE RENT" vs title "House rent"). Still tied -> [MatchResult.Ambiguous]; we never guess,
 * because wrongly marking a bill as paid is worse than asking the user.
 */
class PaymentMatcher(
    private val earlyWindowMillis: Long = 5 * DAY,
    private val lateWindowMillis: Long = 30 * DAY,
) {
    fun match(tx: ParsedTransaction, pending: List<ScheduledPayment>): MatchResult {
        if (tx.direction != TransactionDirection.DEBIT) return MatchResult.NoMatch

        val candidates = pending.filter {
            it.status == PaymentStatus.PENDING &&
                it.amountPaise == tx.amountPaise &&
                tx.occurredAtMillis in (it.dueAtMillis - earlyWindowMillis)..(it.dueAtMillis + lateWindowMillis)
        }
        if (candidates.size <= 1) return candidates.singleOrNull()?.let(MatchResult::Matched) ?: MatchResult.NoMatch

        val named = candidates.filter { titleMatchesCounterparty(it.title, tx.counterparty) }
        return when (named.size) {
            1 -> MatchResult.Matched(named.single())
            0 -> MatchResult.Ambiguous(candidates)
            else -> MatchResult.Ambiguous(named)
        }
    }

    /** True if any meaningful word (3+ letters) of the title appears in the counterparty text. */
    private fun titleMatchesCounterparty(title: String, counterparty: String?): Boolean {
        if (counterparty == null) return false
        val payee = counterparty.lowercase()
        return title.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 3 }.any { payee.contains(it) }
    }

    private companion object {
        const val DAY = 86_400_000L
    }
}
