package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.ScheduledPayment

/** What happened to one incoming message. The caller (worker/UI) reacts to each case. */
sealed interface ProcessResult {
    /** Not a money message (OTP, promo, chat). */
    data object NotATransaction : ProcessResult

    /** Same payment already recorded (e.g. SMS first, now the email). */
    data object Duplicate : ProcessResult

    /** New transaction stored; no scheduled payment matched. */
    data class Recorded(val transaction: ParsedTransaction) : ProcessResult

    /** New transaction stored and it completed [payment]. */
    data class AutoCompleted(val transaction: ParsedTransaction, val payment: ScheduledPayment) : ProcessResult

    /** New transaction stored; several payments fit, user must choose. */
    data class NeedsReview(val transaction: ParsedTransaction, val candidates: List<ScheduledPayment>) : ProcessResult
}
