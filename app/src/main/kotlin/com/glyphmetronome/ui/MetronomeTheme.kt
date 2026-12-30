package com.glyphmetronome.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Labels look like print on a device. Longer texts keep the normal font, which is easier to read.
private val DeviceTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.asPrint(),
        titleLarge = titleLarge.asPrint(),
        titleMedium = titleMedium.asPrint(),
        labelLarge = labelLarge.asPrint(),
        labelMedium = labelMedium.asPrint(),
    )
}

private val DeviceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MetronomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = DeviceShapes,
        typography = DeviceTypography,
        content = content,
    )
}

private fun TextStyle.asPrint() = copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
