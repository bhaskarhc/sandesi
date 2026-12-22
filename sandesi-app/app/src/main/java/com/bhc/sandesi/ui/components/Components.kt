package com.bhc.sandesi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bhc.sandesi.ui.theme.SandesiTheme

/** Big bold page title used at the top of the main tabs (instead of a small app bar). */
@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Small uppercase-style label above a group of items. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The standard card: soft surface, thin outline, large corners. Optional [onClick] makes it tappable
 * with the correct ripple and a minimum touch target.
 */
@Composable
fun SandesiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val shape = MaterialTheme.shapes.large
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors, border = border, content = content)
    } else {
        Card(modifier = modifier, shape = shape, colors = colors, border = border, content = content)
    }
}

/** The signature gradient card: a headline number with supporting text. Used for the payments summary. */
@Composable
fun HeroCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    val extras = SandesiTheme.extras
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(extras.heroGradient),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = extras.onHeroMuted)
            Text(value, style = MaterialTheme.typography.displaySmall, color = extras.onHero)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = extras.onHeroMuted)
            }
        }
    }
}

/** What a [StatusChip] communicates; maps to a colour pair so meaning is consistent app-wide. */
enum class ChipKind { OVERDUE, TODAY, UPCOMING, PAID }

/** Rounded pill showing a payment's state. Colour is never the only signal: the text always says it too. */
@Composable
fun StatusChip(text: String, kind: ChipKind, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (kind) {
        ChipKind.OVERDUE -> scheme.errorContainer to scheme.onErrorContainer
        ChipKind.TODAY -> scheme.secondaryContainer to scheme.onSecondaryContainer
        ChipKind.UPCOMING -> scheme.primaryContainer to scheme.onPrimaryContainer
        ChipKind.PAID -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    }
    Surface(modifier, shape = CircleShape, color = container, contentColor = content) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

/** Circular avatar with the sender's initial on a colour derived from the name, so each contact looks distinct. */
@Composable
fun Avatar(label: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val palette = listOf(
        Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF0D9488), Color(0xFFD97706), Color(0xFFDB2777), Color(0xFF2563EB),
    )
    val color = palette[(label.hashCode() and Int.MAX_VALUE) % palette.size]
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.7f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(avatarInitial(label), style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

/**
 * The letter shown in an avatar. Bank senders look like "VM-HDFCBK": the prefix is routing noise, so we use the
 * first letter after the dash. Phone numbers get "#".
 */
fun avatarInitial(address: String): String {
    val name = address.substringAfter('-', address).trim()
    val first = name.firstOrNull { it.isLetter() }
    return first?.uppercase() ?: "#"
}

/** Friendly placeholder for screens with nothing to show yet. */
@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(88.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(40.dp))
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Rounded container used for the single-line text-field style rows and chat input. */
@Composable
fun PillSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = content,
    )
}
