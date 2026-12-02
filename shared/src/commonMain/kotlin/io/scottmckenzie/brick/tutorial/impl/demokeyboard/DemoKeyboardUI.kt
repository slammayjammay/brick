package io.scottmckenzie.brick.tutorial.impl.demokeyboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.brickui.BrickGridUI
import io.scottmckenzie.brick.brickui.KeyboardThemeColors
import io.scottmckenzie.brick.buffer.BufferViewUI
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.uitextdisplay.TextFieldDisplayUI
import io.scottmckenzie.brick.uitextdisplay.rememberTextFieldDisplayState

private val DisplayGap = 4.dp

// Draws [keyboard]. With [touch] false the keys take no touch.
// Takes the width its parent gives it and sizes its own height: the keyboard
// is 4:3, and [withDisplay] adds a one-row view of the keyboard's text above
// it with a small gap.
// [overlay] is drawn over the keys, in a box the keyboard's size, and may
// draw past its edges.
@Composable
internal fun DemoKeyboardUI(
    keyboard: DemoKeyboard,
    modifier: Modifier = Modifier,
    withDisplay: Boolean = false,
    touch: Boolean = true,
    overlay: (@Composable () -> Unit)? = null,
) {
    val editor = keyboard.editor
    val displayTheme by editor.state.collectSliceAsState { it.activeLayout.config.theme }

    Column(modifier = modifier) {
        if (withDisplay) {
            TextFieldDisplayUI(
                state = rememberTextFieldDisplayState(keyboard.textState, viewport = keyboard.viewport),
                rows = 1,
                colors = KeyboardThemeColors.textDisplay(displayTheme),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(DisplayGap))
        }
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(DemoKeyboard.ASPECT_RATIO)) {
            BrickGridUI(
                holder = editor.state,
                onInput = if (touch) { row, col, input -> editor.onInput(row, col, input) } else null,
                onNotificationTap = if (touch) editor::dismissNotification else null,
                bufferContent = { fontSize ->
                    BufferViewUI(
                        editor.buffer,
                        KeyboardThemeColors.buffer(displayTheme),
                        fontSize,
                        onSelect = editor::moveBufferSelection,
                        touch = touch,
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )
            overlay?.invoke()
        }
    }
}

// An empty box the shape of [DemoKeyboardUI] without its display, for while
// the config the keyboard needs is still loading.
@Composable
internal fun DemoKeyboardPlaceholderUI(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().aspectRatio(DemoKeyboard.ASPECT_RATIO))
}
