package com.bhc.sandesi.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bhc.sandesi.data.remote.google.GoogleNotAuthorizedException
import com.bhc.sandesi.domain.gmail.GmailSyncUseCase
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.usecase.ProcessResult
import com.bhc.sandesi.reminder.PaymentNotifier
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

/**
 * Periodic background job (every ~60 min) that pulls new Gmail messages through the same
 * parse -> dedupe -> match pipeline as SMS. Deliberately NOT expedited: WorkManager runs it in
 * Doze maintenance windows, which is fine for email receipts and avoids excessive wake-ups.
 */
@HiltWorker
class GmailSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sync: GmailSyncUseCase,
    private val state: SyncStateStore,
    private val notifier: PaymentNotifier,
    private val widgets: WidgetRefresher,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!state.gmailConnected.first()) return Result.success() // user disconnected: nothing to do

        return try {
            val result = sync()
            result.results.filterIsInstance<ProcessResult.AutoCompleted>().forEach {
                notifier.cancel(it.payment.id)
                notifier.showAutoCompleted(it.payment)
            }
            if (result.results.any { it is ProcessResult.AutoCompleted }) widgets.refresh()
            Result.success()
        } catch (e: GoogleNotAuthorizedException) {
            // Access was revoked or expired: flag it so Settings asks the user to reconnect.
            state.setGmailConnected(false)
            Result.failure()
        } catch (e: IOException) {
            retryOrGiveUp() // network problem
        } catch (e: HttpException) {
            retryOrGiveUp() // Gmail 5xx / rate limit
        }
    }

    private fun retryOrGiveUp(): Result = if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
