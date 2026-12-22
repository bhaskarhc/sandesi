package com.bhc.sandesi.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bhc.sandesi.MainActivity
import com.bhc.sandesi.R
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.payment.UpiLink
import com.bhc.sandesi.util.formatRupees
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds and shows the payment notifications:
 *  - "due" notification with [Mark Paid] [Snooze] [Pay via UPI] buttons;
 *  - "auto-completed" notification when a confirmation message was matched.
 * Button taps go to [PaymentActionReceiver] (or straight to the UPI app).
 */
@Singleton
class PaymentNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    init {
        // Creating a channel that already exists is a no-op, so this is safe on every start.
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Payment reminders", NotificationManager.IMPORTANCE_HIGH),
        )
    }

    fun showDue(payment: ScheduledPayment) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sandesi)
            .setContentTitle("${payment.title} is due")
            .setContentText("${formatRupees(payment.amountPaise)} - tap to open")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(payment.id))
            .addAction(0, "Mark Paid", actionIntent(payment.id, PaymentActionReceiver.ACTION_MARK_PAID, 1))
            .addAction(0, "Snooze 1h", actionIntent(payment.id, PaymentActionReceiver.ACTION_SNOOZE, 2))

        UpiLink.build(payment.payeeUpi, payment.title, payment.amountPaise)?.let { link ->
            builder.addAction(0, "Pay via UPI", upiIntent(payment.id, link))
        }
        notify(payment.id.toInt(), builder.build())
    }

    fun showAutoCompleted(payment: ScheduledPayment) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sandesi)
            .setContentTitle("${payment.title} marked as paid")
            .setContentText("Payment of ${formatRupees(payment.amountPaise)} confirmed from your messages")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(payment.id))
            .build()
        notify(AUTO_COMPLETED_BASE_ID + payment.id.toInt(), notification)
    }

    /** Removes the "due" notification (after Mark Paid / Snooze). */
    fun cancel(paymentId: Long) = manager.cancel(paymentId.toInt())

    private fun notify(id: Int, notification: android.app.Notification) {
        // The user may have denied the notification permission (Android 13+): skip silently.
        if (manager.areNotificationsEnabled()) manager.notify(id, notification)
    }

    private fun openAppIntent(paymentId: Long): PendingIntent =
        PendingIntent.getActivity(
            context,
            paymentId.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    // Distinct request codes per (payment, button) so PendingIntents do not overwrite each other.
    private fun actionIntent(paymentId: Long, action: String, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            paymentId.toInt() * 10 + slot,
            Intent(context, PaymentActionReceiver::class.java)
                .setAction(action)
                .putExtra(AlarmManagerReminderScheduler.EXTRA_PAYMENT_ID, paymentId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun upiIntent(paymentId: Long, link: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            paymentId.toInt() * 10 + 3,
            Intent(Intent.ACTION_VIEW, Uri.parse(link)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val CHANNEL_ID = "payment_reminders"
        const val AUTO_COMPLETED_BASE_ID = 500_000
    }
}
