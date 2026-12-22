package com.bhc.sandesi.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Card shown on top of the inbox while Sandesi is NOT the default SMS app, with a button that
 * opens the system dialog to make it so. Renders nothing once the role is held.
 * A @Composable function describes UI for the current state; Compose re-runs it when state changes.
 */
@Composable
fun DefaultSmsBanner(viewModel: HomeViewModel = hiltViewModel()) {
    // collectAsState turns the ViewModel's Flow into state; the card disappears when it flips to true.
    val isDefault by viewModel.isDefaultSmsApp.collectAsState()
    if (isDefault) return

    // Launches the system role dialog and tells us when the user comes back.
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }

    Card(Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            if (viewModel.canRequestRole) {
                Text("Make Sandesi your default SMS app to read messages and track payments.")
                Button(onClick = { roleLauncher.launch(viewModel.requestRoleIntent()) }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Set as default SMS app")
                }
            } else {
                Text("This device does not support changing the default SMS app.")
            }
        }
    }
}
