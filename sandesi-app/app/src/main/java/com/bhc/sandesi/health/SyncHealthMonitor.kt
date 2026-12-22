package com.bhc.sandesi.health

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.bhc.sandesi.domain.health.SyncHealthEvaluator
import com.bhc.sandesi.domain.health.SyncHealthInput
import com.bhc.sandesi.domain.health.SyncHealthReport
import com.bhc.sandesi.reminder.ExactAlarmPermission
import com.bhc.sandesi.sms.DefaultSmsRoleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Reads the phone's current settings and asks the domain whether Sandesi can work reliably. */
@Singleton
class SyncHealthMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smsRole: DefaultSmsRoleManager,
) {
    fun check(): SyncHealthReport {
        val power = context.getSystemService(PowerManager::class.java)
        return SyncHealthEvaluator.evaluate(
            SyncHealthInput(
                ignoringBatteryOptimizations = power.isIgnoringBatteryOptimizations(context.packageName),
                exactAlarmsAllowed = ExactAlarmPermission.isGranted(context),
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                isDefaultSmsApp = smsRole.isDefault(),
                manufacturer = Build.MANUFACTURER.orEmpty(),
            ),
        )
    }
}
