package com.bhc.sandesi.rules

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bhc.sandesi.BuildConfig
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleSetSelector
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/** Where the downloaded parser rules are stored (read at app start by the DI module). */
fun rulesOverrideFile(context: Context) = File(context.filesDir, "parser_rules.json")

/**
 * Once a day, downloads the hosted rules JSON and keeps it if it is valid and newer than the bundled
 * rules. This is how a new bank SMS format is supported without a Play Store release.
 * Disabled unless [BuildConfig.RULES_URL] is an https URL. The request carries no user data.
 * New rules take effect the next time the app process starts.
 */
@HiltWorker
class RemoteRulesWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val url = BuildConfig.RULES_URL
        if (!url.startsWith("https://")) return Result.success() // off, or an insecure URL: never fetch

        return try {
            val response = OkHttpClient().newCall(Request.Builder().url(url).build()).execute()
            response.use {
                if (!it.isSuccessful) return Result.retry()
                val text = it.body?.string().orEmpty()
                if (text.length > MAX_BYTES) return Result.failure()

                val bundled = ParserRuleLoader.loadDefault()
                if (RuleSetSelector.choose(bundled, text) !== bundled) {
                    // Write to a temp file then rename, so a crash can never leave a half-written rules file.
                    val target = rulesOverrideFile(appContext)
                    val temp = File(target.parentFile, "${target.name}.tmp").apply { writeText(text) }
                    temp.renameTo(target)
                }
                Result.success()
            }
        } catch (e: IOException) {
            Result.retry()
        }
    }

    companion object {
        private const val MAX_BYTES = 256 * 1024
        private const val NAME = "remote-rules"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RemoteRulesWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
