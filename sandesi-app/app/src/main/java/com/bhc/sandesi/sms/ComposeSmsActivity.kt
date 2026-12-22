package com.bhc.sandesi.sms

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bhc.sandesi.ui.compose.ComposeMessageScreen
import com.bhc.sandesi.ui.theme.SandesiTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Screen opened when another app asks to send an SMS/MMS (links like `sms:+91...?body=hi`, or the
 * share sheet). Android requires a default SMS app to handle these intents. We read the recipient
 * and text from the intent and reuse the in-app compose screen.
 */
@AndroidEntryPoint
class ComposeSmsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val recipient = intent.data?.schemeSpecificPart?.substringBefore('?').orEmpty()
        val body = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        setContent {
            SandesiTheme {
                ComposeMessageScreen(initialRecipient = recipient, initialBody = body, onDone = { finish() })
            }
        }
    }
}
