package com.bhc.sandesi.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.sms.SmsPart
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Queues [ProcessIncomingSmsWorker] for a received SMS. Kept separate so the receiver stays small. */
class IncomingSmsScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** [source] is SMS for text messages and MMS for downloaded multimedia messages. */
    fun enqueue(sourceId: String, message: SmsPart, source: IngestionSource = IngestionSource.SMS) {
        val input = Data.Builder()
            .putString(ProcessIncomingSmsWorker.KEY_SOURCE_ID, sourceId)
            .putString(ProcessIncomingSmsWorker.KEY_SOURCE, source.name)
            .putString(ProcessIncomingSmsWorker.KEY_SENDER, message.address)
            .putString(ProcessIncomingSmsWorker.KEY_BODY, message.body)
            .putLong(ProcessIncomingSmsWorker.KEY_TIMESTAMP, message.timestampMillis)
            .build()

        val request = OneTimeWorkRequestBuilder<ProcessIncomingSmsWorker>()
            .setInputData(input)
            // Expedited = start right away even in Doze. If the system is out of quota, run as normal work.
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        // Unique name per message: a repeated enqueue of the same SMS is ignored (KEEP).
        WorkManager.getInstance(context).enqueueUniqueWork("sms-$sourceId", ExistingWorkPolicy.KEEP, request)
    }
}
