package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.dedupe.TransactionFingerprint
import com.bhc.sandesi.domain.matching.MatchResult
import com.bhc.sandesi.domain.matching.PaymentMatcher
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.parser.MessageParser
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.repository.TransactionRepository

/**
 * The heart of the app: one incoming SMS/email goes through the whole pipeline.
 *
 *   parse -> fingerprint -> store if new -> match to a pending payment -> mark PAID
 *
 * The "mark PAID" step is delegated to [CompletePaymentUseCase], so automatic and manual
 * completion behave identically (including rolling a recurring payment to next month).
 * A "use case" class like this holds one business action, free of Android code, so it is easy to test.
 */
class ProcessIncomingMessageUseCase(
    private val parser: MessageParser,
    private val transactions: TransactionRepository,
    private val payments: ScheduledPaymentRepository,
    private val completePayment: CompletePaymentUseCase,
    private val matcher: PaymentMatcher = PaymentMatcher(),
) {
    // `operator fun invoke` lets callers write `useCase(message)` like a function.
    suspend operator fun invoke(message: RawIncomingMessage): ProcessResult {
        val tx = parser.parse(message) ?: return ProcessResult.NotATransaction

        val isNew = transactions.insertIfNew(tx, TransactionFingerprint.of(tx))
        if (!isNew) return ProcessResult.Duplicate

        return when (val match = matcher.match(tx, payments.getPending())) {
            MatchResult.NoMatch -> ProcessResult.Recorded(tx)
            is MatchResult.Ambiguous -> ProcessResult.NeedsReview(tx, match.candidates)
            is MatchResult.Matched -> {
                completePayment(match.payment.id)
                ProcessResult.AutoCompleted(tx, match.payment)
            }
        }
    }
}
