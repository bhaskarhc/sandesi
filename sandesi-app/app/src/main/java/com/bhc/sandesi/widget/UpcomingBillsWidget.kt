package com.bhc.sandesi.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.bhc.sandesi.MainActivity
import com.bhc.sandesi.domain.widget.BillBucket
import com.bhc.sandesi.domain.widget.WidgetBill
import com.bhc.sandesi.domain.widget.WidgetBillsSelector
import com.bhc.sandesi.util.formatRupees
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dueDay = DateTimeFormatter.ofPattern("dd MMM")
private const val MAX_ROWS = 4

/** Key used to pass the payment id from the widget button to [MarkPaidActionCallback]. */
val PaymentIdKey = ActionParameters.Key<Long>("payment_id")

/**
 * Home-screen widget listing the bills that need attention (overdue, today, upcoming) with a
 * one-tap "Paid" button.
 *
 * Glance lets us describe widgets with Compose-like functions, but they are translated into
 * RemoteViews (the only UI Android widgets can show), so only Glance's own components work here.
 * `provideContent` re-runs when the collected Flow emits, so the widget stays in sync with the database.
 */
class UpcomingBillsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val payments = WidgetEntryPoint.from(context).payments()
        provideContent {
            val all by payments.observeAll().collectAsState(initial = emptyList())
            val bills = WidgetBillsSelector.select(all, System.currentTimeMillis(), ZoneId.systemDefault(), MAX_ROWS)
            BillsContent(bills)
        }
    }
}

@Composable
private fun BillsContent(bills: List<WidgetBill>) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF161A30)))
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java))), // tapping the background opens the app
    ) {
        Text("Upcoming bills", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor()))
        if (bills.isEmpty()) {
            Text("Nothing due. You are all caught up.", style = TextStyle(color = textColor()), modifier = GlanceModifier.padding(top = 8.dp))
        }
        bills.forEach { BillRow(it) }
    }
}

@Composable
private fun BillRow(bill: WidgetBill) {
    val payment = bill.payment
    val dueLabel = when (bill.bucket) {
        BillBucket.OVERDUE -> "Overdue"
        BillBucket.TODAY -> "Today"
        BillBucket.UPCOMING -> Instant.ofEpochMilli(payment.dueAtMillis).atZone(ZoneId.systemDefault()).format(dueDay)
    }
    Row(modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(payment.title, maxLines = 1, style = TextStyle(fontWeight = FontWeight.Medium, color = textColor()))
            Text("${formatRupees(payment.amountPaise)} - $dueLabel", style = TextStyle(fontSize = 12.sp, color = textColor()))
        }
        Button(
            text = "Paid",
            onClick = actionRunCallback<MarkPaidActionCallback>(actionParametersOf(PaymentIdKey to payment.id)),
        )
    }
}

// Dark text on light background and the reverse, chosen automatically by the system theme (palette: Indigo Ink).
private fun textColor() = ColorProvider(day = Color(0xFF1B1A22), night = Color(0xFFEDEBF5))
