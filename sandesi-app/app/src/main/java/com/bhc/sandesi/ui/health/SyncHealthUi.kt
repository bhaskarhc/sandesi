package com.bhc.sandesi.ui.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bhc.sandesi.domain.health.HealthIssue

/**
 * Re-checks health every time the screen comes back to the foreground, so a fix made in system
 * settings shows up immediately when the user returns.
 */
@Composable
private fun RefreshOnResume(onResume: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) onResume() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) } // always unregister to avoid leaks
    }
}

/** Small, non-intrusive banner for the inbox: shown only when something is wrong; tapping opens Settings. */
@Composable
fun SyncHealthBanner(onFix: () -> Unit, viewModel: SyncHealthViewModel = hiltViewModel()) {
    RefreshOnResume(viewModel::refresh)
    val report by viewModel.report.collectAsState()
    // "Not default SMS app" already has its own card on the inbox, so it is not counted twice here.
    val issues = report.issues.filter { it != HealthIssue.NOT_DEFAULT_SMS }
    if (issues.isEmpty()) return

    val count = issues.size
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Sync health: $count ${if (count == 1) "issue" else "issues"} may delay reminders",
                Modifier.padding(vertical = 14.dp).weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onFix) { Text("Fix") }
        }
    }
}

/** Detailed list for Settings: every issue with its own button that opens the right system screen. */
@Composable
fun SyncHealthSection(viewModel: SyncHealthViewModel = hiltViewModel()) {
    RefreshOnResume(viewModel::refresh)
    val report by viewModel.report.collectAsState()
    val context = LocalContext.current

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sync health", style = MaterialTheme.typography.titleMedium)
            if (report.isHealthy) {
                Text("All good. Reminders and background sync should run on time.")
            }
            report.issues.forEach { issue ->
                Column {
                    Text(issue.title, style = MaterialTheme.typography.titleSmall)
                    Text(issue.detail, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { context.startActivity(issue.fixIntent(context)) }) { Text("Open settings") }
                }
            }
            report.oemGuidance?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
