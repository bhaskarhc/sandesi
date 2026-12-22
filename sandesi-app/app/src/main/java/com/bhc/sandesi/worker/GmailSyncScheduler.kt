package com.bhc.sandesi.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Starts, stops and triggers the Gmail background sync. */
class GmailSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager get() = WorkManager.getInstance(context)

    // Only run with a network connection and a not-nearly-empty battery.
    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    /** Enables the hourly sync. KEEP means calling this again does not reset the existing schedule. */
    fun enablePeriodic() {
        val request = PeriodicWorkRequestBuilder<GmailSyncWorker>(PERIOD_MINUTES, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** One immediate sync (app open, "Sync now" button, widget refresh). */
    fun syncNow() {
        val request = OneTimeWorkRequestBuilder<GmailSyncWorker>().setConstraints(constraints).build()
        workManager.enqueueUniqueWork(NOW_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(PERIODIC_NAME)
        workManager.cancelUniqueWork(NOW_NAME)
    }

    private companion object {
        const val PERIODIC_NAME = "gmail-sync-periodic"
        const val NOW_NAME = "gmail-sync-now"
        const val PERIOD_MINUTES = 60L
    }
}
