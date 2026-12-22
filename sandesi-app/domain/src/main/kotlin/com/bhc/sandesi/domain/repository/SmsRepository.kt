package com.bhc.sandesi.domain.repository

import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.model.SmsEntry
import kotlinx.coroutines.flow.Flow

/**
 * Access to the phone's SMS store. An interface so the UI never touches Android's Telephony
 * provider directly, and screens can be tested with a fake.
 */
interface SmsRepository {
    /** Inbox rows, newest first. Re-emits whenever the SMS database changes. */
    fun observeConversations(): Flow<List<Conversation>>

    /** Messages of one thread, oldest first. Re-emits on change. */
    fun observeThread(threadId: Long): Flow<List<SmsEntry>>

    /** Sends [body] to [address] and records it in the Sent box. Throws if sending is not permitted. */
    suspend fun send(address: String, body: String)

    suspend fun markThreadRead(threadId: Long)
}
