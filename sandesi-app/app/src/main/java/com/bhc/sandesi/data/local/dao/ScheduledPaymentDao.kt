package com.bhc.sandesi.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.bhc.sandesi.data.local.entity.ScheduledPaymentEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO = Data Access Object: an interface whose methods Room turns into SQL code at build time
 * (via KSP). We only describe *what* we want; Room generates the *how*.
 */
@Dao
interface ScheduledPaymentDao {
    @Query("SELECT * FROM scheduled_payments ORDER BY dueAtMillis ASC")
    fun observeAll(): Flow<List<ScheduledPaymentEntity>>

    @Query("SELECT * FROM scheduled_payments WHERE id = :id")
    suspend fun getById(id: Long): ScheduledPaymentEntity?

    @Query("SELECT * FROM scheduled_payments WHERE status = 'PENDING' ORDER BY dueAtMillis ASC")
    suspend fun getPending(): List<ScheduledPaymentEntity>

    /** Insert-or-update in one call. Returns the row id (for inserts). */
    @Upsert
    suspend fun upsert(entity: ScheduledPaymentEntity): Long

    @Query("UPDATE scheduled_payments SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM scheduled_payments WHERE id = :id")
    suspend fun delete(id: Long)
}
