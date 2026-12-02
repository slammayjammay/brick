package io.scottmckenzie.brick.brickui.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickui.BrickKeyPress
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.detectGestures
import kotlinx.coroutines.flow.StateFlow

/**
 * A key: a surface that reports each press on it through [onInput],
 * or takes no touch when [onInput] is null. Which action a path chooses is
 * decided by whoever receives the messages.
 *
 * The key's swipe distance, hold delay and repeat timings are read from
 * [holder] when a press starts, and its bindings whenever the press needs
 * them, never kept from an earlier composition. Whether the key looks pressed
 * is also read from [holder], so it changes only when the receiver of
 * [onInput] updates the state. [label] and [theme] are only drawn.
 */
@Composable
fun BrickKeyUI(
    holder: StateFlow<BrickStateType>,
    row: Int,
    col: Int,
    onInput: ((GestureEventType) -> Unit)?,
    modifier: Modifier = Modifier,
    label: String? = null,
    fontSize: TextUnit = 18.sp,
    theme: LayoutThemeType,
) {
    val background = theme.keyBg.toCompose()
    val foreground = theme.keyFg.toCompose()
    val pressedBackground = theme.keyPressedBg.toCompose()
    val pressedForeground = theme.keyPressedFg.toCompose()
    // Only the pressed look is read during composition, so the key redraws
    // only when it changes.
    val showPressed by holder.collectSliceAsState { it.showsPressed(row, col) }

    // The touch code below never restarts, so it outlives every
    // recomposition and must not capture these. The lambdas read the latest
    // values each time instead.
    val currentHolder by rememberUpdatedState(holder)
    val currentRow by rememberUpdatedState(row)
    val currentCol by rememberUpdatedState(col)
    val currentOnInput by rememberUpdatedState(onInput)
    Box(
        modifier = modifier
            .background(if (showPressed) pressedBackground else background)
            .then(
                if (onInput == null) {
                    Modifier
                } else {
                    Modifier.pointerInput(Unit) {
                        detectGestures(
                            newPress = {
                                BrickKeyPress.of(
                                    currentHolder.value.activeLayout.config,
                                    currentHolder.value.gesturesAt(currentRow, currentCol),
                                )
                            },
                            onInput = { currentOnInput?.invoke(it) },
                        )
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.orEmpty(),
            color = if (showPressed) pressedForeground else foreground,
            fontSize = fontSize,
        )
    }
}
