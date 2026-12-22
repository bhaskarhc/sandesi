package com.bhc.sandesi.diagnostics

import android.content.Context
import com.bhc.sandesi.domain.privacy.PiiScrubber
import java.io.File

/**
 * Records crashes to a small local file with personal data removed.
 *
 * Why not send crashes anywhere: Sandesi's promise is that message content never leaves the phone.
 * The text of an exception can accidentally contain message fragments, so [PiiScrubber] removes
 * amounts, numbers, UPI ids and emails first. If you later add Firebase Crashlytics, call
 * `FirebaseCrashlytics.recordException` from the same place and keep the scrubbed message
 * (see docs/PLAY-COMPLIANCE.md).
 */
class LocalCrashReporter(context: Context) {
    private val file = File(context.filesDir, "crash.log")

    /** Installs a handler that logs the crash, then lets Android's normal crash handling continue. */
    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { record(throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun record(throwable: Throwable) {
        if (file.length() > MAX_BYTES) file.delete() // keep the file small: start over when it grows
        val entry = buildString {
            append(System.currentTimeMillis()).append(' ')
            append(throwable.javaClass.name).append(": ").append(PiiScrubber.scrub(throwable.message.orEmpty())).append('\n')
            // Stack frames hold only class names and line numbers, never user data.
            throwable.stackTrace.take(MAX_FRAMES).forEach { append("    at ").append(it).append('\n') }
        }
        file.appendText(entry)
    }

    private companion object {
        const val MAX_BYTES = 50 * 1024L
        const val MAX_FRAMES = 25
    }
}
