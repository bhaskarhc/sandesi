package com.bhc.sandesi.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll

/** Runs when the user taps "Paid" on the widget: completes the payment without opening the app. */
class MarkPaidActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val paymentId = parameters[PaymentIdKey] ?: return
        val entry = WidgetEntryPoint.from(context)
        entry.completePayment()(paymentId)
        entry.notifier().cancel(paymentId) // dismiss its "due" notification if it is showing
        UpcomingBillsWidget().updateAll(context)
    }
}
