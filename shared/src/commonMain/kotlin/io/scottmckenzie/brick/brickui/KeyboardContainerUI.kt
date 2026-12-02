package io.scottmckenzie.brick.brickui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.placement.KeyboardPlacement
import kotlinx.coroutines.flow.StateFlow

// The keyboard container. Its height and lift are fractions of
// [screenHeightDp]; its left and width are fractions of the width it is
// given. Sits at the bottom of the space it is given, or is exactly the
// container's height when given no height.
@Composable
fun KeyboardContainerUI(
    holder: StateFlow<BrickStateType>,
    screenHeightDp: Float,
    onInput: ((row: Int, col: Int, input: GestureEventType) -> Unit)?,
    modifier: Modifier = Modifier,
    onNotificationTap: ((id: Long) -> Unit)? = null,
    bufferContent: (@Composable (fontSize: TextUnit) -> Unit)? = null,
) {
    val geometry by holder.collectSliceAsState { it.activeLayout.geometry }
    val theme by holder.collectSliceAsState { it.activeLayout.config.theme }

    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
        val placement = KeyboardPlacement(
            left = geometry.left,
            width = geometry.width,
            height = geometry.height,
            lift = geometry.lift,
            boxWidthDp = maxWidth.value,
            boxHeightDp = screenHeightDp,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(placement.containerHeightDp.dp)
                .background(theme.containerBg.toCompose()),
        ) {
            BrickGridUI(
                holder = holder,
                onInput = onInput,
                onNotificationTap = onNotificationTap,
                bufferContent = bufferContent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = placement.bodyLeftDp.dp)
                    .width(placement.bodyWidthDp.dp)
                    .height(placement.bodyHeightDp.dp),
            )
        }
    }
}
