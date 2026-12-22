package com.bhc.sandesi.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * New-message form. Used both inside the app and by ComposeSmsActivity, where another app can
 * pre-fill [initialRecipient] / [initialBody]. [onDone] is called after a successful send or on back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeMessageScreen(
    initialRecipient: String = "",
    initialBody: String = "",
    onDone: () -> Unit,
    viewModel: ComposeMessageViewModel = hiltViewModel(),
) {
    var recipient by remember { mutableStateOf(initialRecipient) }
    var body by remember { mutableStateOf(initialBody) }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is ComposeMessageViewModel.State.Sent) onDone()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("New message") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val shape = MaterialTheme.shapes.medium
            OutlinedTextField(recipient, { recipient = it }, Modifier.fillMaxWidth(), shape = shape, label = { Text("To") }, singleLine = true)
            OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), shape = shape, label = { Text("Message") }, minLines = 4)
            (state as? ComposeMessageViewModel.State.Failed)?.let { Text(it.reason, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Button(onClick = { viewModel.send(recipient, body) }, Modifier.fillMaxWidth().height(56.dp)) {
                Text("Send", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
