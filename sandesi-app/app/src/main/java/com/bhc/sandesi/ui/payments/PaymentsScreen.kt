package com.bhc.sandesi.ui.payments

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.reminder.ExactAlarmPermission
import com.bhc.sandesi.util.formatRupees
import com.bhc.sandesi.widget.UpcomingBillsWidgetReceiver
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dueFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a")

/** List of scheduled payments: mark paid, edit and delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (paymentId: Long) -> Unit,
    viewModel: PaymentsViewModel = hiltViewModel(),
) {
    val payments by viewModel.payments.collectAsState()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<ScheduledPayment?>(null) } // payment awaiting delete confirmation

    // Android 13+ needs the user's permission to show notifications: ask once when this screen opens.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payments") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    val widgetManager = AppWidgetManager.getInstance(context)
                    if (widgetManager.isRequestPinAppWidgetSupported) {
                        TextButton(onClick = {
                            // Asks the launcher to show its "Add widget" confirmation.
                            widgetManager.requestPinAppWidget(ComponentName(context, UpcomingBillsWidgetReceiver::class.java), null, null)
                        }) { Text("Add widget") }
                    }
                },
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Add payment") } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!ExactAlarmPermission.isGranted(context)) {
                ExactAlarmCard { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
            }
            if (payments.isEmpty()) {
                Text("No payments yet. Tap + to add rent, bills or EMIs.", Modifier.padding(24.dp))
            } else {
                LazyColumn {
                    items(payments, key = { it.id }) { payment ->
                        PaymentRow(
                            payment,
                            onMarkPaid = { viewModel.markPaid(payment.id) },
                            onEdit = { onEdit(payment.id) },
                            onDelete = { pendingDelete = payment },
                        )
                        HorizontalDivider()
                    }
                }
            }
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
private fun ExactAlarmCard(onAllow: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Allow exact alarms so reminders arrive on time. Without it they may be a few minutes late.")
            TextButton(onClick = onAllow) { Text("Open settings") }
        }
    }
}

@Composable
private fun PaymentRow(payment: ScheduledPayment, onMarkPaid: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val due = Instant.ofEpochMilli(payment.dueAtMillis).atZone(ZoneId.systemDefault()).format(dueFormat)
    val repeat = if (payment.recurrence is Recurrence.Monthly) " - monthly" else ""
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(payment.title, fontWeight = FontWeight.Bold)
                Text("${formatRupees(payment.amountPaise)}$repeat", style = MaterialTheme.typography.bodyMedium)
                Text("Due $due", style = MaterialTheme.typography.labelMedium)
            }
            if (payment.status == PaymentStatus.PENDING) {
                Button(onClick = onMarkPaid) { Text("Mark paid") }
            } else {
                Text(payment.status.name, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row {
            if (payment.status == PaymentStatus.PENDING) TextButton(onClick = onEdit) { Text("Edit") }
            TextButton(onClick = onDelete) { Text("Delete") }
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
