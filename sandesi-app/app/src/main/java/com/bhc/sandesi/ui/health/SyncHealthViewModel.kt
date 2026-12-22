package com.bhc.sandesi.ui.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import com.bhc.sandesi.domain.health.HealthIssue
import com.bhc.sandesi.domain.health.SyncHealthReport
import com.bhc.sandesi.health.SyncHealthMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Holds the latest health report. The screen calls [refresh] each time it returns to the foreground. */
@HiltViewModel
class SyncHealthViewModel @Inject constructor(
    private val monitor: SyncHealthMonitor,
) : ViewModel() {

    private val _report = MutableStateFlow(monitor.check())
    val report: StateFlow<SyncHealthReport> = _report.asStateFlow()

    fun refresh() {
        _report.value = monitor.check()
    }
}

/** The system settings screen that lets the user fix each issue. */
fun HealthIssue.fixIntent(context: Context): Intent =
    when (this) {
        // The list screen avoids the REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission, which Play restricts.
        HealthIssue.BATTERY_OPTIMIZED -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        HealthIssue.EXACT_ALARMS_DENIED ->
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        HealthIssue.NOTIFICATIONS_DISABLED ->
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        HealthIssue.NOT_DEFAULT_SMS -> Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    }
