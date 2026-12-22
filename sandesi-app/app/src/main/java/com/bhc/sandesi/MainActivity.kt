package com.bhc.sandesi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bhc.sandesi.ui.navigation.SandesiNavHost
import com.bhc.sandesi.ui.theme.SandesiTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * The single Activity (window) of the app. With Compose we use one Activity and
 * swap screens inside it, instead of one Activity per screen.
 *
 * `@AndroidEntryPoint` lets Hilt inject dependencies into this class and its ViewModels.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // draw behind the system bars; the theme sets the right icon colours
        // setContent hands the screen over to Compose: everything inside is a @Composable function.
        setContent {
            SandesiTheme {
                SandesiNavHost()
            }
        }
    }
}
