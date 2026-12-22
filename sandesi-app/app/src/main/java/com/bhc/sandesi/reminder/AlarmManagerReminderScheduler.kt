package com.bhc.sandesi.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android implementation of [ReminderScheduler] using AlarmManager.
 *
 * Why AlarmManager and not WorkManager: WorkManager may delay work by many minutes, which is
 * fine for syncing email but wrong for "rent is due now". `setExactAndAllowWhileIdle` fires on
 * time even in Doze (battery-saver) mode.
 *
 * Android 12+ lets users revoke exact alarms; then we fall back to an inexact alarm
 * (a few minutes late is still better than no reminder).
 */
@Singleton
class AlarmManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(payment: ScheduledPayment, atMillis: Long) {
        // A time in the past (overdue payment) fires almost immediately instead of being dropped.
        val trigger = atMillis.coerceAtLeast(System.currentTimeMillis() + MIN_DELAY_MILLIS)
        val intent = pendingIntent(payment.id)
        if (ExactAlarmPermission.isGranted(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
        }
    }

    override fun cancel(paymentId: Long) {
        alarmManager.cancel(pendingIntent(paymentId))
    }

    // One PendingIntent per payment (request code = id), so re-scheduling REPLACES the old alarm.
    private fun pendingIntent(paymentId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            paymentId.toInt(),
            Intent(context, ReminderAlarmReceiver::class.java).putExtra(EXTRA_PAYMENT_ID, paymentId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    companion object {
        const val EXTRA_PAYMENT_ID = "payment_id"
        private const val MIN_DELAY_MILLIS = 2_000L
    }
}

/** Whether the user allows exact alarms (always true below Android 12). */
object ExactAlarmPermission {
    fun isGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}
