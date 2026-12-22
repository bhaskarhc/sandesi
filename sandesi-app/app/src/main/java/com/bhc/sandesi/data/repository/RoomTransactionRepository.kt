package com.bhc.sandesi.data.repository

import com.bhc.sandesi.data.local.dao.TransactionDao
import com.bhc.sandesi.data.local.mapper.toDomain
import com.bhc.sandesi.data.local.mapper.toEntity
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.repository.TransactionRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed [TransactionRepository]. Duplicate detection is enforced by the unique index. */
class RoomTransactionRepository @Inject constructor(
    private val dao: TransactionDao,
) : TransactionRepository {

    // The DAO returns -1 when IGNORE skipped a duplicate row.
    override suspend fun insertIfNew(transaction: ParsedTransaction, fingerprint: String): Boolean =
        dao.insert(transaction.toEntity(fingerprint)) != -1L

    override fun observeRecent(limit: Int): Flow<List<ParsedTransaction>> =
        dao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeAll(): Flow<List<ParsedTransaction>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }
}
