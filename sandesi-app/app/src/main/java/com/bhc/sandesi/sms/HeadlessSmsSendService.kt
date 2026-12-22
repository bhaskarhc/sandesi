package com.bhc.sandesi.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.telephony.SmsManager
import android.telephony.TelephonyManager

/**
 * Handles "quick reply" requests from the system, e.g. replying to a phone call with a text.
 * Android requires every default SMS app to provide this service. It has no screen: it sends the
 * text it is given and stops immediately.
 */
class HeadlessSmsSendService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null // not a bound service

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            // The recipient is in the intent data, e.g. "smsto:+919876543210".
            val recipient = intent.data?.schemeSpecificPart?.substringBefore('?')
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!recipient.isNullOrBlank() && !text.isNullOrBlank()) {
                val sms = getSystemService(SmsManager::class.java)
                sms.sendMultipartTextMessage(recipient, null, sms.divideMessage(text), null, null)
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
