package com.bhc.sandesi.domain.matching

import com.bhc.sandesi.domain.model.ScheduledPayment

/** Outcome of trying to link a debit to a pending scheduled payment. */
sealed interface MatchResult {
    /** Nothing plausible found. */
    data object NoMatch : MatchResult

    /** Exactly one payment fits: safe to auto-complete. */
    data class Matched(val payment: ScheduledPayment) : MatchResult

    /** Several fit equally well: let the user choose rather than guess. */
    data class Ambiguous(val candidates: List<ScheduledPayment>) : MatchResult
}
