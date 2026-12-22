package com.bhc.sandesi.mms

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import java.io.File
import java.util.UUID

/**
 * Starts the download of an MMS from its notification.
 *
 * `SmsManager.downloadMultimediaMessage` fetches the message over the carrier's MMS network and
 * writes the raw PDU into a file we provide (through the library's MmsFileProvider). When it is
 * done, Android fires our [MmsDownloadedReceiver] with the result.
 */
object MmsDownloader {
    const val EXTRA_FILE = "mms_file"
    const val EXTRA_TRANSACTION_ID = "mms_transaction_id"

    fun start(context: Context, notification: MmsNotification) {
        val fileName = "mms-${UUID.randomUUID()}.dat"
        File(context.cacheDir, fileName).createNewFile() // the provider writes into this file
        val contentUri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_CONTENT)
            .authority("${context.packageName}.MmsFileProvider")
            .path(fileName)
            .build()

        val resultIntent = Intent(context, MmsDownloadedReceiver::class.java)
            .putExtra(EXTRA_FILE, fileName)
            .putExtra(EXTRA_TRANSACTION_ID, notification.transactionId)
        // MUTABLE: the system adds the result code and extras to this intent before delivering it.
        val onDone = PendingIntent.getBroadcast(
            context,
            fileName.hashCode(),
            resultIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT,
        )
        context.getSystemService(SmsManager::class.java)
            .downloadMultimediaMessage(context, notification.contentLocation, contentUri, null, onDone)
    }
}
