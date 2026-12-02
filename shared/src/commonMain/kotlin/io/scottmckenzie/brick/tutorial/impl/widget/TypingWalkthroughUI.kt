package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickui.KeyboardThemeColors
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboard
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.DemoKeyboardUI
import io.scottmckenzie.brick.tutorial.impl.demokeyboard.rememberDemoKeyboard
import io.scottmckenzie.brick.tutorial.impl.interactiondemo.DemoPlayerUI
import io.scottmckenzie.brick.tutorial.impl.typing.TypingWalkthroughStepType
import io.scottmckenzie.brick.tutorial.impl.typing.TypingPlanner
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uitextdisplay.TextFieldDisplayUI
import io.scottmckenzie.brick.uitextdisplay.rememberTextFieldDisplayState

private val DISPLAY_PADDING = 8.dp
private val MAX_KEYBOARD_WIDTH = 400.dp
private const val MAX_KEYBOARD_HEIGHT_SHARE = 0.5f
private const val DEMO_WIDTH_SCALE = 0.85f

// Walks the user through typing [target]. Fills the height it is given, with
// the keyboard at the bottom edge to mimic the platform keyboard.
// [horizontalPadding] pads the left and right of everything but the keyboard.
@Composable
internal fun TypingWalkthroughUI(
    target: String,
    config: ConfigType,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    // A new target starts the walkthrough over.
    key(target) { TypingWalkthroughContentUI(target, config, horizontalPadding, modifier) }
}

@Composable
private fun TypingWalkthroughContentUI(
    target: String,
    config: ConfigType,
    horizontalPadding: Dp,
    modifier: Modifier,
) {
    val keyboard = rememberDemoKeyboard(config)
    val activeLayout by keyboard.editor.state.collectSliceAsState { it.activeLayout }
    val typed = keyboard.textState.text.toString()
    val planner = remember(config) { TypingPlanner(config) }
    val next = remember(target, typed, activeLayout) { planner.nextStep(target, typed, activeLayout) }
    val theme = config.layouts.first().config.theme

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // The full width on narrow screens, capped on wide ones, and never
        // taller than half the height so the demo keeps room.
        val keyboardWidth = minOf(maxWidth, MAX_KEYBOARD_WIDTH, maxHeight * (MAX_KEYBOARD_HEIGHT_SHARE * DemoKeyboard.ASPECT_RATIO))
        val demoWidth = keyboardWidth * DEMO_WIDTH_SCALE
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .fillMaxWidth()
                    .background(theme.keyBg.toCompose())
                    .padding(DISPLAY_PADDING),
            ) {
                TextFieldDisplayUI(
                    state = rememberTextFieldDisplayState(keyboard.textState, viewport = keyboard.viewport),
                    rows = 1,
                    colors = KeyboardThemeColors.textDisplay(theme),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (next) {
                    TypingWalkthroughStepType.Done -> Text(Localized.text(Strings.tutorial_typing_done), style = MaterialTheme.typography.titleLarge)
                    is TypingWalkthroughStepType.Gesture -> Box(
                        modifier = Modifier.fillMaxSize(0.8f),
                        contentAlignment = Alignment.Center,
                    ) {
                        DemoPlayerUI(
                            config = config,
                            init = listOf(ImeCommandType.SwitchLayout(next.layoutName, revertAfter = null)),
                            steps = listOf(next.step),
                            modifier = Modifier.widthIn(max = demoWidth).aspectRatio(DemoKeyboard.ASPECT_RATIO),
                        )
                    }
                    null -> {}
                }
            }
            DemoKeyboardUI(
                keyboard = keyboard,
                modifier = Modifier.align(Alignment.CenterHorizontally).width(keyboardWidth),
            )
        }
    }
}
