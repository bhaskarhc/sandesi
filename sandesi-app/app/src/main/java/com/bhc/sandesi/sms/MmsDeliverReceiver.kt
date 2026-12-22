package com.bhc.sandesi.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.bhc.sandesi.mms.MmsDownloader
import com.bhc.sandesi.mms.MmsPdus

/**
 * Android requires every default SMS app to receive incoming MMS notifications (WAP push).
 *
 * Flow: the notification only says "a message is waiting at this URL" -> we parse it -> ask Android
 * to download the message. The downloaded content is handled by `MmsDownloadedReceiver`.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        val data = intent.getByteArrayExtra("data") ?: return
        val notification = MmsPdus.parseNotification(data) ?: return // not an MMS notification, or malformed
        runCatching { MmsDownloader.start(context, notification) } // e.g. no MMS network: nothing more we can do
    }
}
