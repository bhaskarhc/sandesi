package com.bhc.sandesi.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = LightPrimary, onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer, onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary, onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer, onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary, onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer, onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground, onBackground = LightOnSurface,
    surface = LightSurface, onSurface = LightOnSurface,
    surfaceVariant = Color(0xFFF1EDE6), onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF6F2EA), surfaceContainerHigh = Color(0xFFEFEAE1), surfaceContainerHighest = Color(0xFFE8E2D8),
    outline = LightOutline, outlineVariant = LightOutlineVariant,
    error = LightError, errorContainer = LightErrorContainer, onErrorContainer = LightOnErrorContainer,
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary, onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer, onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary, onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer, onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary, onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer, onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground, onBackground = DarkOnSurface,
    surface = DarkSurface, onSurface = DarkOnSurface,
    surfaceVariant = Color(0xFF1D2140), onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF080A12), surfaceContainerLow = Color(0xFF0F1222),
    surfaceContainer = Color(0xFF161A30), surfaceContainerHigh = Color(0xFF1D2140), surfaceContainerHighest = Color(0xFF262B4D),
    outline = DarkOutline, outlineVariant = DarkOutlineVariant,
    error = DarkError, errorContainer = DarkErrorContainer, onErrorContainer = DarkOnErrorContainer,
)

/** Large, friendly corners (Material 3 "expressive" direction): cards and sheets feel soft and premium. */
private val SandesiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Brand-specific colours that Material's ColorScheme has no slot for (gradients, status colours).
 * Read them anywhere with `SandesiTheme.extras`, so screens never hard-code a colour.
 */
@Immutable
data class SandesiExtras(
    /** Hero cards and outgoing chat bubbles. */
    val heroGradient: Brush,
    val onHero: Color,
    val onHeroMuted: Color,
)

private val LightExtras = SandesiExtras(
    heroGradient = Brush.linearGradient(listOf(BrandIndigo, BrandViolet)),
    onHero = Color.White,
    onHeroMuted = Color(0xCCFFFFFF),
)

private val DarkExtras = SandesiExtras(
    heroGradient = Brush.linearGradient(listOf(BrandIndigoDeep, BrandVioletDeep)),
    onHero = Color.White,
    onHeroMuted = Color(0xB3FFFFFF),
)

private val LocalExtras = staticCompositionLocalOf { LightExtras }

/** Access point for the extras, mirroring `MaterialTheme.colorScheme`. */
object SandesiTheme {
    val extras: SandesiExtras
        @Composable @ReadOnlyComposable get() = LocalExtras.current
}

/**
 * App-wide look. It follows the phone's dark/light setting automatically, so the palette is consistent
 * in both. Colours, type and shapes all live in this package: change one value and the whole app follows.
 */
@Composable
fun SandesiTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors: ColorScheme = if (darkTheme) DarkColors else LightColors

    // Edge-to-edge: make system bar icons dark on the light theme and light on the dark theme.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExtras provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialTheme(colorScheme = colors, typography = SandesiTypography, shapes = SandesiShapes, content = content)
    }
}
