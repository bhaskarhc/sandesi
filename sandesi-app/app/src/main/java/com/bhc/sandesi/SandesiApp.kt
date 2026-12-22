package com.bhc.sandesi

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.bhc.sandesi.billing.PlayBillingManager
import com.bhc.sandesi.diagnostics.LocalCrashReporter
import com.bhc.sandesi.rules.RemoteRulesWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * The Application object: Android creates exactly one of these when the process starts,
 * before any screen, receiver or worker.
 *
 * `@HiltAndroidApp` makes Hilt generate the dependency-injection container here, so every
 * other class can ask for its dependencies instead of constructing them by hand.
 *
 * Implementing [Configuration.Provider] tells WorkManager to create workers through Hilt
 * (the default WorkManager initializer is disabled in the manifest).
 */
@HiltAndroidApp
class SandesiApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var billing: PlayBillingManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        LocalCrashReporter(this).install()
        billing.connectAndRefresh()
        RemoteRulesWorker.schedule(this)
    }
}
