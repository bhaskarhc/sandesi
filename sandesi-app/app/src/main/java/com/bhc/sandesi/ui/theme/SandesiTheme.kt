package com.bhc.sandesi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(primary = Color(0xFF1B5E8A))
private val DarkColors = darkColorScheme(primary = Color(0xFF8CC4EB))

/**
 * App-wide look (colours, later typography/shapes). Every screen is wrapped in this,
 * so changing a colour here restyles the whole app. Follows the phone's dark/light setting.
 */
@Composable
fun SandesiTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
