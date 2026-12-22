package com.bhc.sandesi.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.domain.usecase.ProcessResult
import com.bhc.sandesi.reminder.PaymentNotifier
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import androidx.hilt.work.HiltWorker

/**
 * Background job that runs the parse -> dedupe -> match pipeline for one SMS.
 * Using WorkManager (instead of doing it inside the receiver) means the work survives the receiver
 * finishing and is retried automatically if it fails.
 *
 * `@HiltWorker` + `@AssistedInject`: Hilt supplies our dependencies; WorkManager supplies the
 * `@Assisted` context and parameters.
 */
@HiltWorker
class ProcessIncomingSmsWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processMessage: ProcessIncomingMessageUseCase,
    private val notifier: PaymentNotifier,
    private val widgets: WidgetRefresher,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val sender = inputData.getString(KEY_SENDER) ?: return Result.failure()
        val body = inputData.getString(KEY_BODY) ?: return Result.failure()
        val message = RawIncomingMessage(
            sourceId = inputData.getString(KEY_SOURCE_ID) ?: return Result.failure(),
            source = inputData.getString(KEY_SOURCE)?.let { name -> IngestionSource.entries.firstOrNull { it.name == name } }
                ?: IngestionSource.SMS,
            sender = sender,
            subject = null,
            body = body,
            receivedAtMillis = inputData.getLong(KEY_TIMESTAMP, System.currentTimeMillis()),
        )
        return try {
            val result = processMessage(message)
            // Tell the user when a confirmation message completed one of their reminders.
            if (result is ProcessResult.AutoCompleted) {
                notifier.cancel(result.payment.id) // the "due" notification is now stale
                notifier.showAutoCompleted(result.payment)
                widgets.refresh()
            }
            Result.success()
        } catch (e: Exception) {
            // Retry a few times (e.g. database briefly busy), then give up instead of looping forever.
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    // Required on Android 10/11 for expedited work: shown only if the system runs us as a foreground service.
    override suspend fun getForegroundInfo(): ForegroundInfo = ProcessingNotification.foregroundInfo(applicationContext)

    companion object {
        const val KEY_SOURCE_ID = "source_id"
        const val KEY_SOURCE = "source"
        const val KEY_SENDER = "sender"
        const val KEY_BODY = "body"
        const val KEY_TIMESTAMP = "timestamp"
        private const val MAX_ATTEMPTS = 3
    }
}
