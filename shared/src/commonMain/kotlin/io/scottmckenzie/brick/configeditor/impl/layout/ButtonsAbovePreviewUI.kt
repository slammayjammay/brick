package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType

// [buttons] above a preview of [previewLayout] in [orientation], scrolling
// together when they do not fit.
@Composable
internal fun ButtonsAbovePreviewUI(
    previewLayout: LayoutType,
    orientation: OrientationType?,
    modifier: Modifier = Modifier,
    onCellTap: (CellPositionType) -> Unit = {},
    buttons: @Composable ColumnScope.() -> Unit,
) {
    // The preview takes drags as gestures, so its height is capped to leave
    // room to scroll from. A spacer pushes it to the bottom when there is room.
    BoxWithConstraints(modifier = modifier) {
        val previewMaxHeight = 320.dp.coerceAtMost(maxHeight * 0.7f)
        val density = LocalDensity.current
        var buttonsHeightPx by remember { mutableFloatStateOf(0f) }
        var previewHeightPx by remember { mutableFloatStateOf(0f) }
        val availableHeightPx = with(density) { maxHeight.toPx() }
        val spacerHeight = with(density) {
            (availableHeightPx - buttonsHeightPx - previewHeightPx).coerceAtLeast(0f).toDp()
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.onSizeChanged { buttonsHeightPx = it.height.toFloat() },
                content = buttons,
            )
            Spacer(modifier = Modifier.height(spacerHeight))
            LayoutPreviewUI(
                layout = previewLayout,
                orientation = orientation,
                onCellTap = onCellTap,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(max = previewMaxHeight)
                    .onSizeChanged { previewHeightPx = it.height.toFloat() },
            )
        }
    }
}
