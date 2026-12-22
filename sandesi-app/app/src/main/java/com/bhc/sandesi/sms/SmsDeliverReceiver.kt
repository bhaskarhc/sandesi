package com.bhc.sandesi.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.bhc.sandesi.worker.IncomingSmsScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Entry point for every incoming SMS while Sandesi is the default SMS app.
 *
 * Flow: Android sends SMS_DELIVER -> we merge multipart fragments -> save to the system inbox ->
 * hand the text to an expedited background worker that does the (slower) parsing.
 * The receiver itself stays tiny because Android kills receivers that run more than ~10 seconds.
 */
@AndroidEntryPoint
class SmsDeliverReceiver : BroadcastReceiver() {
    @Inject lateinit var inboxWriter: SmsInboxWriter // lateinit: Hilt fills these after construction
    @Inject lateinit var scheduler: IncomingSmsScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent).mapNotNull { sms ->
            val address = sms.originatingAddress ?: return@mapNotNull null
            SmsPart(address, sms.messageBody.orEmpty(), sms.timestampMillis)
        }
        val messages = SmsPartsMerger.merge(parts)

        // goAsync keeps the receiver alive while we touch the content provider off the main thread.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                messages.forEach { message ->
                    val sourceId = inboxWriter.write(message) ?: "${message.address}-${message.timestampMillis}"
                    scheduler.enqueue(sourceId, message)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
