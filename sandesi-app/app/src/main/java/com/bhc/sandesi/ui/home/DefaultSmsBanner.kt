package com.bhc.sandesi.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Card shown on top of the inbox while Sandesi is NOT the default SMS app, with a button that
 * opens the system dialog to make it so. It animates away once the role is held.
 */
@Composable
fun DefaultSmsBanner(viewModel: HomeViewModel = hiltViewModel()) {
    // collectAsState turns the ViewModel's Flow into state; the card disappears when it flips to true.
    val isDefault by viewModel.isDefaultSmsApp.collectAsState()

    // Launches the system role dialog and tells us when the user comes back.
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }

    AnimatedVisibility(visible = !isDefault) {
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Make Sandesi your SMS app", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                if (viewModel.canRequestRole) {
                    Text(
                        "Receive bank messages here so payments are detected and your reminders complete themselves.",
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Button(onClick = { roleLauncher.launch(viewModel.requestRoleIntent()) }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Set as default SMS app")
                    }
                } else {
                    Text("This device does not support changing the default SMS app.", Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}
