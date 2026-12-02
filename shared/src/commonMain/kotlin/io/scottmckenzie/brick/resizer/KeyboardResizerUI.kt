package io.scottmckenzie.brick.resizer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickui.KeyboardContainerUI
import io.scottmckenzie.brick.brickui.collectSliceAsState
import io.scottmckenzie.brick.resizer.impl.ResizerExitBarUI
import io.scottmckenzie.brick.resizer.impl.ResizerHandlesUI
import kotlinx.coroutines.flow.MutableStateFlow

// [layout] drawn at the size being dragged, starting from its own, with
// handles to drag its geometry and grid weights. Heights are fractions of
// [screenHeightDp], and the keyboard sits at the bottom of the space given.
// Reset moves the handles to [resetGeometry] and [resetGridWeights] and saves
// nothing. Draws nothing behind the keyboard's container.
@Composable
fun KeyboardResizerUI(
    layout: LayoutType,
    screenHeightDp: Float,
    resetGeometry: GeometryType,
    resetGridWeights: GridWeightsType,
    onSave: (GeometryType, GridWeightsType) -> Unit,
    onCancel: () -> Unit,
) {
    var geometry by remember { mutableStateOf(layout.geometry) }
    var gridWeights by remember { mutableStateOf(layout.gridWeights) }
    val previewState = BrickStateType(activeLayout = layout.copy(geometry = geometry, gridWeights = gridWeights))
    // One holder for as long as the resizer is shown, updated in place.
    val previewHolder = remember { MutableStateFlow(previewState) }
    SideEffect { previewHolder.value = previewState }

    val shownGeometry by previewHolder.collectSliceAsState { it.activeLayout.geometry }

    Box(modifier = Modifier.fillMaxSize()) {
        KeyboardContainerUI(
            holder = previewHolder,
            screenHeightDp = screenHeightDp,
            onInput = null,
            modifier = Modifier.fillMaxSize(),
        )
        ResizerHandlesUI(
            keyboardGeometry = geometry,
            screenHeightDp = screenHeightDp,
            gridWeights = gridWeights,
            rowCount = layout.cells.size,
            colCount = layout.cells.first().size,
            onGeometryChange = { geometry = it },
            onWeightsChange = { gridWeights = it },
        )
        // Placed from the flow like the keyboard, so the two move together.
        ResizerExitBarUI(
            keyboardGeometry = shownGeometry,
            screenHeightDp = screenHeightDp,
            theme = layout.config.theme,
            onSave = { onSave(geometry, gridWeights) },
            onCancel = onCancel,
            onReset = {
                geometry = resetGeometry
                gridWeights = resetGridWeights
            },
        )
    }
}
