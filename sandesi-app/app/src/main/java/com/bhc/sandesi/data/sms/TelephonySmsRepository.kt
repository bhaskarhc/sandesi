package com.bhc.sandesi.data.sms

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SmsManager
import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import com.bhc.sandesi.domain.repository.SmsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * [SmsRepository] backed by Android's Telephony content provider (the system SMS database).
 *
 * Reading flow: a ContentObserver pings us whenever SMS data changes -> we re-query -> the UI gets
 * a fresh list through a Flow. All provider calls run on Dispatchers.IO (never the main thread).
 */
@Singleton
class TelephonySmsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SmsRepository {

    private val resolver: ContentResolver = context.contentResolver

    /** Emits once immediately and again on every SMS change. `callbackFlow` bridges an Android callback into a Flow. */
    private val changes: Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) } // cleanup when the collector stops
    }

    override fun observeAllMessages(): Flow<List<SmsEntry>> =
        changes.map { query(selection = null, args = null) }.flowOn(Dispatchers.IO)

    override suspend fun deleteMessages(ids: List<Long>): Int = withContext(Dispatchers.IO) {
        try {
            ids.sumOf { id -> resolver.delete(Uri.parse("content://sms/$id"), null, null) }
        } catch (_: SecurityException) {
            0 // only the default SMS app may delete messages
        }
    }

    override fun observeThread(threadId: Long): Flow<List<SmsEntry>> =
        changes.map {
            query(selection = "${Telephony.Sms.THREAD_ID} = ?", args = arrayOf(threadId.toString()))
                .sortedBy { it.timestampMillis }
        }.flowOn(Dispatchers.IO)

    override suspend fun send(address: String, body: String) = withContext(Dispatchers.IO) {
        val sms = context.getSystemService(SmsManager::class.java)
        sms.sendMultipartTextMessage(address, null, sms.divideMessage(body), null, null)
        // Android does not record messages sent by a default SMS app: we must save it ourselves.
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 1)
        }
        resolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        Unit
    }

    override suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply { put(Telephony.Sms.READ, 1) }
        try {
            resolver.update(
                Telephony.Sms.CONTENT_URI,
                values,
                "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                arrayOf(threadId.toString()),
            )
        } catch (_: SecurityException) {
            // Not the default SMS app: the system refuses writes; nothing to do.
        }
        Unit
    }

    private fun query(selection: String?, args: Array<String>?): List<SmsEntry> {
        val projection = arrayOf(
            Telephony.Sms._ID, Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
        )
        return try {
            // "LIMIT" in the sort order is a long-standing trick the SMS provider honours.
            resolver.query(Uri.parse("content://sms"), projection, selection, args, "date DESC LIMIT $MAX_ROWS")
                ?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(
                                SmsEntry(
                                    id = cursor.getLong(0),
                                    threadId = cursor.getLong(1),
                                    address = cursor.getString(2).orEmpty(),
                                    body = cursor.getString(3).orEmpty(),
                                    timestampMillis = cursor.getLong(4),
                                    direction = if (cursor.getInt(5) == Telephony.Sms.MESSAGE_TYPE_INBOX) SmsDirection.INCOMING else SmsDirection.OUTGOING,
                                    isRead = cursor.getInt(6) == 1,
                                ),
                            )
                        }
                    }
                } ?: emptyList()
        } catch (_: SecurityException) {
            emptyList() // READ_SMS not granted yet: show an empty inbox instead of crashing
        }
    }

    private companion object {
        const val MAX_ROWS = 3000
    }
}
