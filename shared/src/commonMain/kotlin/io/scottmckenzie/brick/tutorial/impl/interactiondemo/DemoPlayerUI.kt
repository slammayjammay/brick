package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.rememberDemoKeyboard
import kotlinx.coroutines.delay

// The finger stays up this long before each step.
private const val STEP_PAUSE_MS = 400L

// The result of the last step stays shown this long before the play restarts.
private const val END_HOLD_MS = 1000L

// Plays [steps] in order on a keyboard that runs [init] at startup, over and
// over. What the steps type and switch is captured as real input. Each play
// starts on a fresh keyboard with empty text.
// The finger may draw past the keyboard's edges.
@Composable
internal fun DemoPlayerUI(
    config: ConfigType,
    init: List<BrickCommandType>,
    steps: List<DemoStepType>,
    modifier: Modifier = Modifier,
    withDisplay: Boolean = false,
) {
    var playCount by remember(config, init, steps) { mutableIntStateOf(0) }
    key(config, init, steps, playCount) {
        val keyboard = rememberDemoKeyboard(config, init)
        val editor = keyboard.editor
        var demo by remember { mutableStateOf<GesturePlayback?>(null) }
        LaunchedEffect(keyboard) {
            for (step in steps) {
                delay(STEP_PAUSE_MS)
                val next = GesturePlayback(editor.state, editor::onInput, step.row, step.col, step.gesture)
                demo = next
                val startMs = withFrameMillis { it }
                var timeMs = 0L
                while (timeMs < next.durationMs) {
                    timeMs = withFrameMillis { it - startMs }
                    next.seek(timeMs)
                }
            }
            delay(END_HOLD_MS)
            playCount++
        }
        DemoKeyboardUI(
            keyboard = keyboard,
            modifier = modifier,
            withDisplay = withDisplay,
            touch = false,
            overlay = demo?.let { playing ->
                { DemoFingerUI(editor.state, playing.finger, playing.row, playing.col) }
            },
        )
    }
}
