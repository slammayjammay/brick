package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.runtime.Composable
import io.scottmckenzie.brick.brickui.BrickKeyboardUI

// The keyboard, with heights as fractions of [screenHeightDp], or the failure
// message when there is no keyboard.
@Composable
internal fun SystemKeyboardUI(state: SessionStateType, screenHeightDp: Float) {
    when (state) {
        is SessionStateType.Ready -> BrickKeyboardUI(state.keyboard, screenHeightDp)
        is SessionStateType.Failed -> SystemKeyboardFailureUI(state.message)
    }
}
