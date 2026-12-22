package com.bhc.sandesi.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarms are wiped when the phone reboots (and when the app is updated), so we re-arm a reminder
 * for every pending payment here. Without this, reminders would silently stop after a restart.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var payments: ScheduledPaymentRepository
    @Inject lateinit var reminders: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                payments.getPending().forEach { reminders.schedule(it) }
            } finally {
                pending.finish()
            }
        }
    }
}
