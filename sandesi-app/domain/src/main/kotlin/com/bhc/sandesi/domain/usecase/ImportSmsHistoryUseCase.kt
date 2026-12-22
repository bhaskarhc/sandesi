package com.bhc.sandesi.domain.usecase

import com.bhc.sandesi.domain.dedupe.TransactionFingerprint
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.parser.MessageParser
import com.bhc.sandesi.domain.repository.SmsRepository
import com.bhc.sandesi.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first

/**
 * Reads the existing SMS inbox once and records every bank transaction found, so the Banking page is
 * filled from day one. It only RECORDS: no payment matching and no notifications, because these are
 * old messages. Safe to run again: duplicates are rejected by the fingerprint.
 */
class ImportSmsHistoryUseCase(
    private val sms: SmsRepository,
    private val parser: MessageParser,
    private val transactions: TransactionRepository,
) {
    /** Returns how many NEW transactions were added. */
    suspend operator fun invoke(): Int {
        var added = 0
        sms.observeAllMessages().first()
            .filter { it.direction == SmsDirection.INCOMING }
            .forEach { entry ->
                val raw = RawIncomingMessage("sms-${entry.id}", IngestionSource.SMS, entry.address, null, entry.body, entry.timestampMillis)
                val tx = parser.parse(raw) ?: return@forEach
                if (transactions.insertIfNew(tx, TransactionFingerprint.of(tx))) added++
            }
        return added
    }
}
