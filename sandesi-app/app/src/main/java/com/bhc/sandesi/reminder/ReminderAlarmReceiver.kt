package com.bhc.sandesi.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Fires when a payment's alarm goes off: shows the "due" notification if it is still PENDING. */
@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var payments: ScheduledPaymentRepository
    @Inject lateinit var notifier: PaymentNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmManagerReminderScheduler.EXTRA_PAYMENT_ID, -1)
        if (id < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Re-check status: it may have been paid (via SMS) after the alarm was armed.
                payments.getById(id)?.takeIf { it.status == PaymentStatus.PENDING }?.let(notifier::showDue)
            } finally {
                pending.finish()
            }
        }
    }
}
