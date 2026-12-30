package com.glyphmetronome.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The finest colors that an LLM could recommend.

// The only colour among the greys. It marks the tempo and the start button.
private val Signal = Color(0xFFD71920)

/** The panel with the beat and the tempo looks like the back of the phone, so it is dark in both themes. */
internal object PanelColors {
    val background = Color(0xFF161616)
    val lit = Color(0xFFFFFFFF)
    val unlit = Color(0xFF303030)
    val label = Color(0xFFB0B0B0)
}

internal val LightColors = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9D9D9),
    onPrimaryContainer = Color(0xFF111111),
    secondary = Color(0xFF4A4A4A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDEDEDE),
    onSecondaryContainer = Color(0xFF111111),
    tertiary = Signal,
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F2F2),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFF2F2F2),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFDEDEDE),
    onSurfaceVariant = Color(0xFF555555),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F2),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE6E6E6),
    surfaceContainerHighest = Color(0xFFDEDEDE),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0xFFBDBDBD),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF111111),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFF2F2F2),
    secondary = Color(0xFFC4C4C4),
    onSecondary = Color(0xFF111111),
    secondaryContainer = Color(0xFF2A2A2A),
    onSecondaryContainer = Color(0xFFF2F2F2),
    tertiary = Signal,
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E0E0E),
    surfaceContainer = Color(0xFF1C1C1C),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2A2A2A),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFF4A4A4A),
)
