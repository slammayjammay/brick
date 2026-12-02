package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.brickui.BrickKeyboardUI
import io.scottmckenzie.brick.resizer.KeyboardResizerUI

// The keyboard, or the resizer while [resizer] is open, with heights as
// fractions of [screenHeightDp]. The keyboard takes only its own height; the
// resizer is drawn in a full-width box [screenHeightDp] tall. The failure
// message when there is no keyboard.
@Composable
internal fun SystemKeyboardUI(
    state: SessionStateType,
    resizer: ResizerStateType?,
    screenHeightDp: Float,
    onResizerSave: (GeometryType, GridWeightsType) -> Unit,
    onResizerCancel: () -> Unit,
) {
    when (state) {
        is SessionStateType.Ready -> if (resizer != null) {
            // A new opening starts again from the keyboard's size.
            key(resizer) {
                Box(Modifier.fillMaxWidth().height(screenHeightDp.dp)) {
                    KeyboardResizerUI(
                        layout = resizer.layout,
                        screenHeightDp = screenHeightDp,
                        resetGeometry = resizer.resetGeometry,
                        resetGridWeights = resizer.resetGridWeights,
                        onSave = onResizerSave,
                        onCancel = onResizerCancel,
                    )
                }
            }
        } else {
            BrickKeyboardUI(state.keyboard, screenHeightDp)
        }
        is SessionStateType.Failed -> SystemKeyboardFailureUI(state.message)
    }
}
