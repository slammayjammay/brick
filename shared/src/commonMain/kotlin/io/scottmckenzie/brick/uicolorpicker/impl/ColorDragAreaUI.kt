package io.scottmckenzie.brick.uicolorpicker.impl

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private val THUMB_RADIUS = 10.dp
private val THUMB_BORDER_WIDTH = 2.dp
private val THUMB_BORDER = Color(0xFF808080)

// A box the user drags a thumb around in. [x] and [y] place the thumb and
// [onChange] reports where the pointer is, both as fractions of the box from
// 0 to 1. The caller gives the box its size, shape and background through
// [modifier].
@Composable
internal fun ColorDragAreaUI(
    x: Float,
    y: Float,
    onChange: (x: Float, y: Float, commit: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnChange by rememberUpdatedState(onChange)
    Box(
        modifier = modifier
            .pointerDrag { offset, size, commit ->
                if (size.width > 0 && size.height > 0) {
                    latestOnChange(
                        (offset.x / size.width).coerceIn(0f, 1f),
                        (offset.y / size.height).coerceIn(0f, 1f),
                        commit,
                    )
                }
            }
            .drawWithContent {
                drawContent()
                drawThumb(x, y)
            },
    )
}

// Tracks one pointer from down through move to up or cancel, reporting its
// position on every step and flagging the last one as the commit. Unlike
// detectDragGestures, this also fires for a tap with no movement.
private fun Modifier.pointerDrag(
    onChange: (offset: Offset, size: IntSize, commit: Boolean) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        var last = down.position
        onChange(last, size, false)
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            last = change.position
            if (!change.pressed) break
            change.consume()
            onChange(last, size, false)
        }
        onChange(last, size, true)
    }
}

private fun DrawScope.drawThumb(x: Float, y: Float) {
    val center = Offset(x * size.width, y * size.height)
    val radius = THUMB_RADIUS.toPx()
    val borderWidth = THUMB_BORDER_WIDTH.toPx()
    drawCircle(Color.White, radius, center)
    drawCircle(THUMB_BORDER, radius - borderWidth / 2f, center, style = Stroke(borderWidth))
}
