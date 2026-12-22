package com.bhc.sandesi.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bhc.sandesi.domain.reminder.ReminderScheduler
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Handles the notification buttons: Mark Paid and Snooze. */
@AndroidEntryPoint
class PaymentActionReceiver : BroadcastReceiver() {
    @Inject lateinit var completePayment: CompletePaymentUseCase
    @Inject lateinit var payments: ScheduledPaymentRepository
    @Inject lateinit var reminders: ReminderScheduler
    @Inject lateinit var notifier: PaymentNotifier
    @Inject lateinit var widgets: WidgetRefresher

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmManagerReminderScheduler.EXTRA_PAYMENT_ID, -1)
        if (id < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_PAID -> completePayment(id)
                    ACTION_SNOOZE -> payments.getById(id)?.let { reminders.schedule(it, System.currentTimeMillis() + SNOOZE_MILLIS) }
                }
                notifier.cancel(id)
                widgets.refresh()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.bhc.sandesi.action.MARK_PAID"
        const val ACTION_SNOOZE = "com.bhc.sandesi.action.SNOOZE"
        private const val SNOOZE_MILLIS = 60 * 60 * 1000L
    }
}
