package com.glyphmetronome.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A flat key whose corners get sharper while it is pressed. */
@Composable
internal fun DeviceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = ControlHeight.button,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick = onClick,
    shapes = ButtonDefaults.shapes(
        shape = MaterialTheme.shapes.large,
        pressedShape = MaterialTheme.shapes.small,
    ),
    modifier = modifier.heightIn(min = height),
    enabled = enabled,
    colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColorFor(color)),
    elevation = null,
    contentPadding = PaddingValues(Spacing.small),
    content = content,
)
