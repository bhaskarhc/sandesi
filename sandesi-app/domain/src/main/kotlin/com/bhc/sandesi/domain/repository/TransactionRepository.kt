package com.bhc.sandesi.domain.repository

import com.bhc.sandesi.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow

/** Storage contract for transactions extracted from SMS/email. */
interface TransactionRepository {
    /**
     * Stores [transaction] unless one with the same [fingerprint] already exists
     * (the same payment seen via SMS and email). Returns `true` if it was new.
     */
    suspend fun insertIfNew(transaction: ParsedTransaction, fingerprint: String): Boolean

    fun observeRecent(limit: Int): Flow<List<ParsedTransaction>>

    /** Every stored transaction, newest first (Banking page and Insights). */
    fun observeAll(): Flow<List<ParsedTransaction>>
}
