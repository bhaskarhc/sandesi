package com.bhc.sandesi.domain.repository

import com.bhc.sandesi.domain.model.SmsEntry
import kotlinx.coroutines.flow.Flow

/**
 * Access to the phone's SMS store. An interface so the UI never touches Android's Telephony
 * provider directly, and screens can be tested with a fake.
 */
interface SmsRepository {
    /** Recent messages (newest first). The inbox tabs are built from this. Re-emits whenever the SMS database changes. */
    fun observeAllMessages(): Flow<List<SmsEntry>>

    /** Messages of one thread, oldest first. Re-emits on change. */
    fun observeThread(threadId: Long): Flow<List<SmsEntry>>

    /** Sends [body] to [address] and records it in the Sent box. Throws if sending is not permitted. */
    suspend fun send(address: String, body: String)

    suspend fun markThreadRead(threadId: Long)

    /** Deletes messages by id. Returns how many were deleted (0 when Sandesi is not the default SMS app). */
    suspend fun deleteMessages(ids: List<Long>): Int
}
