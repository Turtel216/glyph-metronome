package com.glyphmetronome.ui

import androidx.compose.ui.unit.dp

/** Every gap and padding comes from this grid of 8 dp, with one half step. */
internal object Spacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

/** Heights of the controls. None is smaller than a comfortable touch target. */
internal object ControlHeight {
    val icon = 48.dp
    val row = 56.dp
    val button = 72.dp
    val mainButton = 96.dp
}
