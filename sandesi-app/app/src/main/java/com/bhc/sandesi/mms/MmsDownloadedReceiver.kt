package com.bhc.sandesi.mms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SubscriptionManager
import com.bhc.sandesi.domain.mms.MmsMessageMapper
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.sms.SmsPart
import com.bhc.sandesi.worker.IncomingSmsScheduler
import com.google.android.mms.pdu_alt.PduParser
import com.google.android.mms.pdu_alt.PduPersister
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives the result of an MMS download. On success: read the downloaded PDU, save it into the
 * system MMS store (a default SMS app must do this, otherwise the message would be lost for other
 * apps), then hand its text to the normal payment pipeline.
 */
@AndroidEntryPoint
class MmsDownloadedReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: IncomingSmsScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val fileName = intent.getStringExtra(MmsDownloader.EXTRA_FILE) ?: return
        val transactionId = intent.getStringExtra(MmsDownloader.EXTRA_TRANSACTION_ID).orEmpty()
        val file = File(context.cacheDir, fileName)
        val downloadSucceeded = resultCode == Activity.RESULT_OK // read now: only valid while onReceive runs

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (downloadSucceeded && file.exists()) handle(context, file.readBytes(), transactionId)
            } finally {
                file.delete() // never leave downloaded message content in the cache
                pending.finish()
            }
        }
    }

    private fun handle(context: Context, bytes: ByteArray, transactionId: String) {
        persistToSystem(context, bytes)

        val mms = MmsPdus.parseRetrieveConf(bytes) ?: return
        val now = System.currentTimeMillis()
        val id = mms.messageId ?: "mms-$transactionId-$now"
        val raw = MmsMessageMapper.toRaw(id, mms.sender, mms.subject, mms.textParts, now) ?: return
        scheduler.enqueue(raw.sourceId, SmsPart(raw.sender, listOfNotNull(raw.subject, raw.body.ifBlank { null }).joinToString("\n"), now), IngestionSource.MMS)
    }

    // Best effort: a failure here must not stop payment detection, so errors are swallowed.
    private fun persistToSystem(context: Context, bytes: ByteArray) {
        runCatching {
            val pdu = PduParser(bytes, true).parse() ?: return
            PduPersister.getPduPersister(context)
                .persist(pdu, Telephony.Mms.Inbox.CONTENT_URI, true, true, null, SubscriptionManager.getDefaultSmsSubscriptionId())
        }
    }
}
