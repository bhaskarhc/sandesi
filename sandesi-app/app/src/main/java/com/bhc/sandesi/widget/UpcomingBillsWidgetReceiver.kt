package com.bhc.sandesi.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The system-facing entry of the widget; declared in the manifest. It just points at [UpcomingBillsWidget]. */
class UpcomingBillsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpcomingBillsWidget()
}

/** Lets other code ask "redraw the widgets now" (after adding a payment, auto-completion, ...). */
class WidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun refresh() = UpcomingBillsWidget().updateAll(context)
}
