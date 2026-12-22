package com.bhc.sandesi.sms

import android.content.ContentResolver
import android.content.ContentValues
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import javax.inject.Inject

/**
 * Saves an incoming SMS into the system inbox (the Telephony content provider).
 *
 * Why we must do this: when Android delivers SMS to the *default* SMS app it does NOT store the
 * message itself. If we skipped this step, the message would be lost and other apps/backups
 * would never see it.
 */
class SmsInboxWriter @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val resolver: ContentResolver = context.contentResolver

    /** Returns the new row id as a string, or `null` if the write was refused (not default app). */
    fun write(part: SmsPart): String? {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, part.address)
            put(Telephony.Sms.BODY, part.body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.DATE_SENT, part.timestampMillis)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.SEEN, 0)
        }
        return try {
            resolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)?.lastPathSegment
        } catch (_: SecurityException) {
            null
        }
    }
}
