package io.scottmckenzie.brick.configeditor.impl.cell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.sp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.GesturePress
import io.scottmckenzie.brick.gesture.GestureSetType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.gesture.detectGestures

// One key that reports the gesture path drawn on it, without running any
// command.
@Composable
internal fun GestureRecorderUI(
    label: String,
    gestureThresholdDp: Float,
    holdDelayMs: Long,
    theme: LayoutThemeType,
    onGesture: (GestureType) -> Unit,
    onPauseStart: () -> Unit = {},
    onGestureEnd: () -> Unit = {},
    onPathUpdate: (GestureType) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val background = theme.keyBg.toCompose()
    val foreground = theme.keyFg.toCompose()
    val pressedBackground = theme.keyPressedBg.toCompose()
    val pressedForeground = theme.keyPressedFg.toCompose()
    var pressed by remember { mutableStateOf(false) }

    val currentOnGesture by rememberUpdatedState(onGesture)
    val currentOnPauseStart by rememberUpdatedState(onPauseStart)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentOnPathUpdate by rememberUpdatedState(onPathUpdate)
    val currentThresholdDp by rememberUpdatedState(gestureThresholdDp)
    val currentHoldDelayMs by rememberUpdatedState(holdDelayMs)

    Box(
        modifier = modifier
            .background(if (pressed) pressedBackground else background)
            .pointerInput(Unit) {
                detectGestures(
                    newPress = {
                        GesturePress(
                            currentThresholdDp,
                            currentHoldDelayMs,
                            GestureSetType.HOLD_ANYWHERE,
                        )
                    },
                    onInput = { input ->
                        when (input) {
                            GestureEventType.Started -> {
                                pressed = true
                                currentOnPathUpdate(emptyList())
                                currentOnPauseStart()
                            }
                            is GestureEventType.PathChanged -> {
                                currentOnPathUpdate(input.path)
                                if (input.path.lastOrNull() != DirectionType.Hold) currentOnPauseStart()
                            }
                            is GestureEventType.RepeatTick -> {}
                            is GestureEventType.Released -> {
                                pressed = false
                                currentOnGesture(input.path)
                                currentOnGestureEnd()
                            }
                            GestureEventType.Cancelled -> {
                                pressed = false
                                currentOnGestureEnd()
                            }
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (pressed) pressedForeground else foreground, fontSize = 18.sp)
    }
}
