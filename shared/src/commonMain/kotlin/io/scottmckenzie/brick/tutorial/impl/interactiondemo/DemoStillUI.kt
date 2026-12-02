package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.rememberDemoKeyboard

// A keyboard that runs [init] at startup and takes no touch, showing [step]
// at the moment before the finger lifts, or no finger when [step] is null.
// The finger may draw past the keyboard's edges.
@Composable
internal fun DemoStillUI(
    config: ConfigType,
    init: List<BrickCommandType>,
    step: DemoStepType?,
    modifier: Modifier = Modifier,
    withDisplay: Boolean = false,
) {
    val keyboard = rememberDemoKeyboard(config, init)
    val editor = keyboard.editor
    val demo = remember(keyboard, step) {
        step?.let {
            GesturePlayback(editor.state, editor::onInput, it.row, it.col, it.gesture).apply {
                seek(durationMs - 1)
            }
        }
    }
    DemoKeyboardUI(
        keyboard = keyboard,
        modifier = modifier,
        withDisplay = withDisplay,
        touch = false,
        overlay = demo?.let { still ->
            { DemoFingerUI(editor.state, still.finger, still.row, still.col) }
        },
    )
}
