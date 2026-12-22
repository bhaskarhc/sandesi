package com.bhc.sandesi.ui.payments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.ui.components.SandesiCard
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Form to schedule (or edit) a payment, e.g. "House rent, 20000, monthly, starting 1 Jan". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentScreen(onDone: () -> Unit, viewModel: AddPaymentViewModel = hiltViewModel()) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf(true) }
    var dueDate by remember { mutableStateOf(LocalDate.now().plusDays(1)) }
    var showDatePicker by remember { mutableStateOf(false) }
    val state by viewModel.state.collectAsState()
    val initial by viewModel.initial.collectAsState()

    // When editing, copy the loaded payment into the form fields (once it has loaded).
    LaunchedEffect(initial) {
        initial?.let {
            title = it.title
            amount = BigDecimal(it.amountPaise).movePointLeft(2).toPlainString()
            upi = it.payeeUpi.orEmpty()
            monthly = it.recurrence is Recurrence.Monthly
            dueDate = Instant.ofEpochMilli(it.dueAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        }
    }

    LaunchedEffect(state) {
        if (state is AddPaymentViewModel.State.Saved) onDone()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.editingId == null) "Add payment" else "Edit payment") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val shape = MaterialTheme.shapes.medium
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), shape = shape, label = { Text("Title (e.g. House rent)") }, singleLine = true)
            OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), shape = shape, label = { Text("Amount in rupees") }, singleLine = true)
            OutlinedTextField(upi, { upi = it }, Modifier.fillMaxWidth(), shape = shape, label = { Text("Payee UPI id (optional)") }, singleLine = true)

            SandesiCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Repeat every month", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (monthly) "Reminder returns on day ${dueDate.dayOfMonth} each month" else "One time only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = monthly, onCheckedChange = { monthly = it })
                }
            }

            SandesiCard(Modifier.fillMaxWidth(), onClick = { showDatePicker = true }) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text("Due date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(dueDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")), style = MaterialTheme.typography.titleMedium)
                        Text("Reminder at 9:00 AM", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            (state as? AddPaymentViewModel.State.Invalid)?.let { Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

            Button(
                onClick = { viewModel.save(title, amount, upi, monthly, dueDate) },
                Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Save", style = MaterialTheme.typography.titleMedium) }
            Column(Modifier.height(24.dp)) {}
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    // The picker returns midnight UTC of the chosen day; read it back as a plain calendar date.
                    pickerState.selectedDateMillis?.let { dueDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = pickerState) }
    }
}
