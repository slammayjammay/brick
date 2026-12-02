package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.brickui.BrickKeyboardUI
import io.scottmckenzie.brick.brickui.KeyboardThemeColors
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.orientation.ScreenOrientation
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.tutorial.impl.tryout.TryOutCommandDialogUI
import io.scottmckenzie.brick.tutorial.impl.tryout.TryOutKeyboard
import io.scottmckenzie.brick.tutorial.impl.tryout.TryOutModeButtonUI
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uitextdisplay.TextFieldDisplayUI
import io.scottmckenzie.brick.uitextdisplay.rememberTextFieldDisplayState

private const val DISPLAY_ROWS = 4
private val DisplaySpacing = 8.dp
private val DisplayBorderWidth = 1.dp
private const val DISPLAY_BORDER_ALPHA = 0.5f

// The <TryOut/> markdown widget: a keyboard to type with freely, below the
// text it types. Fills the height it is given. Calls [loadConfig] each time it
// is shown, and is empty until the config loads. [horizontalPadding] pads the
// left and right of everything but the keyboard.
@Composable
internal fun TryOutWidgetUI(
    loadConfig: suspend () -> ConfigLoadResultType,
    clipboard: TextClipboard,
    horizontalPadding: Dp,
) {
    val loaded by produceState<ConfigLoadResultType?>(null, loadConfig) { value = loadConfig() }
    when (val result = loaded) {
        is ConfigLoadResultType.Failed -> Text(
            Localized.text(Strings.keyboard_notice_load_failed, result.message),
            Modifier.padding(horizontal = horizontalPadding),
        )
        is ConfigLoadResultType.Loaded -> TryOutUI(result.config, result.notices, clipboard, horizontalPadding)
        null -> {}
    }
}

@Composable
private fun TryOutUI(
    config: ConfigType,
    notices: List<DisplayText>,
    clipboard: TextClipboard,
    horizontalPadding: Dp,
) {
    val scope = rememberCoroutineScope()
    val orientation = ScreenOrientation.current()
    val tryOut = remember(config, clipboard) { TryOutKeyboard(scope, clipboard, config, orientation, notices) }
    DisposableEffect(tryOut) { onDispose(tryOut::stop) }
    SideEffect { tryOut.setOrientation(orientation) }
    val keyboard = tryOut.keyboard

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val displayTheme by keyboard.state.collectSliceAsState { it.activeLayout.config.theme }
        val displayColors = KeyboardThemeColors.textDisplay(displayTheme)
        Column(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(DisplaySpacing),
        ) {
            TryOutModeButtonUI(
                mode = keyboard.mode,
                onSelect = { keyboard.mode = it },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            TextFieldDisplayUI(
                state = rememberTextFieldDisplayState(tryOut.textState, viewport = tryOut.viewport),
                rows = DISPLAY_ROWS,
                colors = displayColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = DisplayBorderWidth,
                        color = displayColors.text.copy(alpha = DISPLAY_BORDER_ALPHA),
                    ),
            )
        }
        BrickKeyboardUI(keyboard, maxHeight.value, Modifier.fillMaxSize())
    }
    keyboard.askedCommands?.let { TryOutCommandDialogUI(it, onClose = keyboard::dismissAsked) }
}
