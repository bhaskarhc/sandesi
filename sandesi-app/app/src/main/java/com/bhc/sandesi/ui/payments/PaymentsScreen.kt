package com.bhc.sandesi.ui.payments

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.payment.DueLabel
import com.bhc.sandesi.domain.payment.DuePayment
import com.bhc.sandesi.reminder.ExactAlarmPermission
import com.bhc.sandesi.ui.components.ChipKind
import com.bhc.sandesi.ui.components.EmptyState
import com.bhc.sandesi.ui.components.HeroCard
import com.bhc.sandesi.ui.components.SandesiCard
import com.bhc.sandesi.ui.components.ScreenHeader
import com.bhc.sandesi.ui.components.SectionLabel
import com.bhc.sandesi.ui.components.StatusChip
import com.bhc.sandesi.util.formatRupees
import com.bhc.sandesi.widget.UpcomingBillsWidgetReceiver
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dueFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a")

/** The Payments tab: a summary hero card, then payments grouped by urgency. */
@Composable
fun PaymentsScreen(
    onAdd: () -> Unit,
    onEdit: (paymentId: Long) -> Unit,
    viewModel: PaymentsViewModel = hiltViewModel(),
) {
    val overview by viewModel.overview.collectAsState()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<ScheduledPayment?>(null) } // payment awaiting delete confirmation

    // Android 13+ needs the user's permission to show notifications: ask once when this screen opens.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                // The label inside the FAB is hidden from accessibility services by Material, so name the button explicitly.
                modifier = Modifier.semantics { contentDescription = "Add payment" },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add payment") },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ScreenHeader("Payments") }
            item {
                val next = overview.next
                HeroCard(
                    label = "PENDING",
                    value = formatRupees(overview.pendingTotalPaise),
                    supporting = if (next == null) "You are all caught up" else "Next: ${next.payment.title} - ${DueLabel.of(next.daysUntilDue)}",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item { WidgetButton(context) }
            if (!ExactAlarmPermission.isGranted(context)) {
                item { ExactAlarmCard { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) } }
            }
            if (overview.pendingCount == 0 && overview.paid.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Payments,
                        title = "No payments yet",
                        message = "Add rent, bills or EMIs. Sandesi reminds you and marks them paid when the bank message arrives.",
                    )
                }
            }
            if (overview.needsAttention.isNotEmpty()) {
                item { SectionLabel("NEEDS ATTENTION") }
                items(overview.needsAttention, key = { it.payment.id }) { due ->
                    DuePaymentCard(due, viewModel, onEdit, onDelete = { pendingDelete = due.payment })
                }
            }
            if (overview.upcoming.isNotEmpty()) {
                item { SectionLabel("UPCOMING") }
                items(overview.upcoming, key = { it.payment.id }) { due ->
                    DuePaymentCard(due, viewModel, onEdit, onDelete = { pendingDelete = due.payment })
                }
            }
            if (overview.paid.isNotEmpty()) {
                item { SectionLabel("PAID") }
                items(overview.paid, key = { it.id }) { payment ->
                    PaymentCard(
                        payment = payment,
                        chipText = "Paid",
                        chipKind = ChipKind.PAID,
                        onMarkPaid = null,
                        onEdit = null,
                        onDelete = { pendingDelete = payment },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item { Column(Modifier.padding(bottom = 96.dp)) {} } // room so the floating button never covers the last card
        }
    }

    pendingDelete?.let { payment ->
        ConfirmDeleteDialog(
            payment,
            onConfirm = {
                viewModel.delete(payment.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun DuePaymentCard(due: DuePayment, viewModel: PaymentsViewModel, onEdit: (Long) -> Unit, onDelete: () -> Unit) {
    val kind = when {
        due.daysUntilDue < 0 -> ChipKind.OVERDUE
        due.daysUntilDue == 0 -> ChipKind.TODAY
        else -> ChipKind.UPCOMING
    }
    PaymentCard(
        payment = due.payment,
        chipText = DueLabel.of(due.daysUntilDue),
        chipKind = kind,
        onMarkPaid = { viewModel.markPaid(due.payment.id) },
        onEdit = { onEdit(due.payment.id) },
        onDelete = onDelete,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/**
 * One payment: title, big amount, status chip, due date and actions. Pass `null` for an action to hide it
 * (paid items cannot be marked paid or edited). Stateless, so it can be tested in isolation.
 */
@Composable
fun PaymentCard(
    payment: ScheduledPayment,
    chipText: String,
    chipKind: ChipKind,
    onMarkPaid: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val due = Instant.ofEpochMilli(payment.dueAtMillis).atZone(ZoneId.systemDefault()).format(dueFormat)
    val repeats = if (payment.recurrence is Recurrence.Monthly) "Repeats monthly" else "One time"
    SandesiCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(payment.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                StatusChip(chipText, chipKind)
            }
            Text(formatRupees(payment.amountPaise), style = MaterialTheme.typography.headlineMedium)
            Text("$due  -  $repeats", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                if (onEdit != null) {
                    IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Edit ${payment.title}") }
                }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Delete ${payment.title}") }
                if (onMarkPaid != null && payment.status == PaymentStatus.PENDING) {
                    // Teal = "done" everywhere in the app, so the action that completes a payment matches the Paid chip.
                    FilledTonalButton(
                        onClick = onMarkPaid,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                    ) { Text("Mark paid") }
                }
            }
        }
    }
}

@Composable
private fun WidgetButton(context: android.content.Context) {
    val widgetManager = AppWidgetManager.getInstance(context)
    if (!widgetManager.isRequestPinAppWidgetSupported) return
    TextButton(
        onClick = {
            // Asks the launcher to show its "Add widget" confirmation.
            widgetManager.requestPinAppWidget(ComponentName(context, UpcomingBillsWidgetReceiver::class.java), null, null)
        },
        modifier = Modifier.padding(horizontal = 8.dp),
    ) { Text("Add widget to home screen") }
}

@Composable
private fun ExactAlarmCard(onAllow: () -> Unit) {
    SandesiCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(20.dp)) {
            Text("Allow exact alarms so reminders arrive on time. Without it they may be a few minutes late.", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAllow) { Text("Open settings") }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(payment: ScheduledPayment, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete payment?") },
        text = { Text("\"${payment.title}\" and its reminder will be removed. Its calendar event is deleted too if Calendar is connected.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
