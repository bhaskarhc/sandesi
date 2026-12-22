package com.bhc.sandesi.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bhc.sandesi.data.remote.google.GoogleService
import com.bhc.sandesi.domain.entitlement.FREE_PENDING_PAYMENT_LIMIT
import com.bhc.sandesi.domain.entitlement.Plan
import com.bhc.sandesi.ui.components.SandesiCard
import com.bhc.sandesi.ui.components.ScreenHeader
import com.bhc.sandesi.ui.health.SyncHealthSection

/** The Settings tab: sync health, plan, and the Gmail and Google Calendar connections. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val gmailConnected by viewModel.gmailConnected.collectAsState()
    val calendarConnected by viewModel.calendarConnected.collectAsState()
    val plan by viewModel.plan.collectAsState()
    val consent by viewModel.consent.collectAsState()
    val message by viewModel.message.collectAsState()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    // Launcher for Google's consent screen; its result goes back to the ViewModel.
    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        viewModel.onConsentResult(it.data)
    }
    LaunchedEffect(consent) {
        consent?.let { consentLauncher.launch(IntentSenderRequest.Builder(it).build()) }
    }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader("Settings")
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SyncHealthSection()
                ProCard(plan = plan, onUpgrade = { (context as? Activity)?.let(viewModel::upgrade) })
                ServiceCard(
                    title = "Gmail",
                    connected = gmailConnected,
                    connectedText = "Connected. Sandesi checks for bills and payment receipts about once an hour. " +
                        "Email is read on this device only, with read-only access.",
                    disconnectedText = "Connect Gmail to detect bills and payment receipts from email. Read-only; nothing leaves your device.",
                    onConnect = { viewModel.connect(GoogleService.GMAIL) },
                    onDisconnect = { viewModel.disconnect(GoogleService.GMAIL) },
                    extraAction = "Sync now" to viewModel::syncGmailNow,
                )
                ServiceCard(
                    title = "Google Calendar",
                    connected = calendarConnected,
                    connectedText = "Connected. Your scheduled payments appear as calendar events and stay in sync when you edit, pay or delete them.",
                    disconnectedText = "Connect Google Calendar to see payment due dates in your calendar. Sandesi only manages events it created.",
                    onConnect = { viewModel.connect(GoogleService.CALENDAR) },
                    onDisconnect = { viewModel.disconnect(GoogleService.CALENDAR) },
                )
                Column(Modifier.padding(bottom = 16.dp)) {}
            }
        }
    }
}

/** Shows the current plan and, on the free plan, the upgrade button. */
@Composable
fun ProCard(plan: Plan, onUpgrade: () -> Unit) {
    SandesiCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sandesi Pro", style = MaterialTheme.typography.titleMedium)
            if (plan == Plan.PRO) {
                Text("You have Pro: unlimited payments, Gmail bill detection and Google Calendar sync.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(
                    "Free plan: SMS tracking, reminders and the widget, up to $FREE_PENDING_PAYMENT_LIMIT pending payments. Pro unlocks unlimited payments, Gmail and Calendar.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onUpgrade) { Text("Upgrade to Pro") }
            }
        }
    }
}

/** One card per Google service: explanation plus Connect, or Disconnect (and an optional extra button) when linked. */
@Composable
fun ServiceCard(
    title: String,
    connected: Boolean,
    connectedText: String,
    disconnectedText: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    extraAction: Pair<String, () -> Unit>? = null,
) {
    SandesiCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(if (connected) connectedText else disconnectedText, style = MaterialTheme.typography.bodyMedium)
            if (connected) {
                extraAction?.let { (label, action) -> Button(onClick = action) { Text(label) } }
                OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
            } else {
                Button(onClick = onConnect) { Text("Connect $title") }
            }
        }
    }
}
