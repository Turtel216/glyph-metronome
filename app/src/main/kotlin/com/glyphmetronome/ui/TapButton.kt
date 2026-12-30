package com.glyphmetronome.ui

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import com.glyphmetronome.R
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Counts a tap when the finger lands.*/
@Composable
internal fun TapButton(onTap: (Duration) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.tap_tempo)
    val currentOnTap by rememberUpdatedState(onTap)

    DeviceButton(
        onClick = {},
        modifier = modifier
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = label
                onClick {
                    currentOnTap(SystemClock.uptimeMillis().milliseconds)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    currentOnTap(down.uptimeMillis.milliseconds)
                }
            },
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
