package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.placement.GridPlacement
import kotlinx.coroutines.flow.StateFlow

// The circle's radius, as a fraction of the keyboard's width.
private const val RADIUS_FRACTION = 0.05f
private const val ALPHA = 0.8f

// The demo finger, drawn as a circle centered on the key at ([row], [col]) of
// the keyboard drawn from [holder], moved by the finger's offset. Fills a box
// the keyboard's size, and draws past its edges when the finger leaves it.
// Draws nothing when the active layout has no cell at ([row], [col]). The
// circle uses the theme's overlay foreground.
@Composable
internal fun DemoFingerUI(
    holder: StateFlow<BrickStateType>,
    finger: StateFlow<FingerOffsetType?>,
    row: Int,
    col: Int,
    modifier: Modifier = Modifier,
) {
    val layout by holder.collectSliceAsState { it.activeLayout }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (layout.cells.getOrNull(row)?.getOrNull(col) == null) return@BoxWithConstraints
        val cell = GridPlacement(
            bodyWidth = maxWidth.value,
            bodyHeight = maxHeight.value,
            rowCount = layout.cells.size,
            colCount = layout.cells.first().size,
            rowWeights = layout.gridWeights.rowWeights,
            colWeights = layout.gridWeights.colWeights,
        ).cell(row, col)
        val fingerColor = layout.config.theme.overlayFg.toCompose()
        DemoFingerCircleUI(
            finger = finger,
            cellCenterXDp = (cell.left + cell.right) / 2,
            cellCenterYDp = (cell.top + cell.bottom) / 2,
            radius = maxWidth * RADIUS_FRACTION,
            color = fingerColor.copy(alpha = fingerColor.alpha * ALPHA),
        )
    }
}

// The circle. Its own composable so that a finger move redraws only the
// circle, not the cell lookup.
@Composable
private fun DemoFingerCircleUI(
    finger: StateFlow<FingerOffsetType?>,
    cellCenterXDp: Float,
    cellCenterYDp: Float,
    radius: Dp,
    color: Color,
) {
    val position by finger.collectAsState()
    val at = position ?: return
    Box(
        modifier = Modifier
            .offset(x = (cellCenterXDp + at.xDp).dp - radius, y = (cellCenterYDp + at.yDp).dp - radius)
            .size(radius * 2)
            .background(color, CircleShape),
    )
}
