package io.scottmckenzie.brick.resizer.impl

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.placement.KeyboardPlacement
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.resizer.impl.ResizerDrag.Edge
import kotlin.math.roundToInt

/** Drag-target thickness of each outer edge handle. */
private const val EDGE_HANDLE_THICKNESS_DP: Float = 36f

/** Drag-target thickness of each inner row/column border handle. */
private const val INNER_HANDLE_THICKNESS_DP: Float = 36f

/** Side length of each corner and inner-intersection hit target. */
private const val CORNER_HANDLE_SIZE_DP: Float = 36f

/**
 * The resizer overlay: transparent hit targets over every border
 * (outer edges, corners, inner row/column borders, intersections),
 * plus a full-body move layer, over a keyboard at the bottom of the space
 * given with heights as fractions of [screenHeightDp]. Reports geometry
 * changes via [onGeometryChange] and weight changes via [onWeightsChange].
 */
@Composable
fun ResizerHandlesUI(
    keyboardGeometry: GeometryType,
    screenHeightDp: Float,
    gridWeights: GridWeightsType,
    rowCount: Int,
    colCount: Int,
    onGeometryChange: (GeometryType) -> Unit,
    onWeightsChange: (GridWeightsType) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val boxWidthPx = constraints.maxWidth.toFloat()
        val boxHeightPx = with(density) { screenHeightDp.dp.toPx() }

        val placement = KeyboardPlacement(
            left = keyboardGeometry.left,
            width = keyboardGeometry.width,
            height = keyboardGeometry.height,
            lift = keyboardGeometry.lift,
            boxWidthDp = maxWidth.value,
            boxHeightDp = screenHeightDp,
        )
        val bodyWidthDp = placement.bodyWidthDp
        val bodyHeightDp = placement.bodyHeightDp
        val bodyWidthPx = with(density) { bodyWidthDp.dp.toPx() }
        val bodyHeightPx = with(density) { bodyHeightDp.dp.toPx() }
        val bodyLeftPx = with(density) { placement.bodyLeftDp.dp.toPx() }
        val liftPx = with(density) { placement.liftDp.dp.toPx() }

        fun fraction(px: Float, totalPx: Float) = if (totalPx > 0f) px / totalPx else 0f

        fun dragEdges(vararg edges: Edge): (Float, Float) -> Unit = { dragX, dragY ->
            onGeometryChange(
                ResizerDrag.edges(
                    keyboardGeometry,
                    edges.toSet(),
                    fraction(dragX, boxWidthPx),
                    fraction(dragY, boxHeightPx),
                ),
            )
        }

        fun dragBorders(row: Int?, col: Int?): (Float, Float) -> Unit = { dragX, dragY ->
            onWeightsChange(
                ResizerDrag.borders(
                    gridWeights,
                    row,
                    col,
                    fraction(dragX, bodyWidthPx),
                    fraction(dragY, bodyHeightPx),
                ),
            )
        }


        // TODO: grid line positions are computed here and in GridPlacement
        // separately; give them one owner.
        fun lineAfterDp(weights: List<Float>, index: Int, bodySizeDp: Float): Dp =
            (weights.take(index + 1).sum() * bodySizeDp).dp

        val handleDp = EDGE_HANDLE_THICKNESS_DP.dp
        val innerHandleDp = INNER_HANDLE_THICKNESS_DP.dp
        val cornerDp = CORNER_HANDLE_SIZE_DP.dp

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(bodyWidthDp.dp)
                .height(bodyHeightDp.dp)
                .offset {
                    IntOffset(
                        bodyLeftPx.roundToInt(),
                        -liftPx.roundToInt(),
                    )
                },
        ) {
            // Move layer: beneath all border targets. Fills the body only.
            ResizerDragHandle(Modifier.fillMaxSize(), "resize-move") { dragX, dragY ->
                onGeometryChange(
                    ResizerDrag.move(
                        keyboardGeometry,
                        fraction(dragX, boxWidthPx),
                        fraction(dragY, boxHeightPx),
                    ),
                )
            }

            ResizerDragHandle(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(handleDp)
                    .offset(y = -handleDp / 2),
                "resize-handle-top",
                dragEdges(Edge.TOP),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(handleDp)
                    .offset(y = handleDp / 2),
                "resize-handle-bottom",
                dragEdges(Edge.BOTTOM),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().width(handleDp)
                    .offset(x = -handleDp / 2),
                "resize-handle-left",
                dragEdges(Edge.LEFT),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(handleDp)
                    .offset(x = handleDp / 2),
                "resize-handle-right",
                dragEdges(Edge.RIGHT),
            )

            ResizerDragHandle(
                Modifier.align(Alignment.TopStart).size(cornerDp)
                    .offset(x = -cornerDp / 2, y = -cornerDp / 2),
                "resize-corner-tl",
                dragEdges(Edge.TOP, Edge.LEFT),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.TopEnd).size(cornerDp)
                    .offset(x = cornerDp / 2, y = -cornerDp / 2),
                "resize-corner-tr",
                dragEdges(Edge.TOP, Edge.RIGHT),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.BottomStart).size(cornerDp)
                    .offset(x = -cornerDp / 2, y = cornerDp / 2),
                "resize-corner-bl",
                dragEdges(Edge.BOTTOM, Edge.LEFT),
            )
            ResizerDragHandle(
                Modifier.align(Alignment.BottomEnd).size(cornerDp)
                    .offset(x = cornerDp / 2, y = cornerDp / 2),
                "resize-corner-br",
                dragEdges(Edge.BOTTOM, Edge.RIGHT),
            )

            for (i in 0 until rowCount - 1) {
                ResizerDragHandle(
                    Modifier.fillMaxWidth().height(innerHandleDp)
                        .offset(y = lineAfterDp(gridWeights.rowWeights, i, bodyHeightDp) - innerHandleDp / 2),
                    "resize-row-$i",
                    dragBorders(row = i, col = null),
                )
            }

            for (j in 0 until colCount - 1) {
                ResizerDragHandle(
                    Modifier.fillMaxHeight().width(innerHandleDp)
                        .offset(x = lineAfterDp(gridWeights.colWeights, j, bodyWidthDp) - innerHandleDp / 2),
                    "resize-col-$j",
                    dragBorders(row = null, col = j),
                )
            }

            for (i in 0 until rowCount - 1) {
                for (j in 0 until colCount - 1) {
                    ResizerDragHandle(
                        Modifier.size(cornerDp).offset(
                            x = lineAfterDp(gridWeights.colWeights, j, bodyWidthDp) - cornerDp / 2,
                            y = lineAfterDp(gridWeights.rowWeights, i, bodyHeightDp) - cornerDp / 2,
                        ),
                        "resize-intersection-$i-$j",
                        dragBorders(row = i, col = j),
                    )
                }
            }
        }
    }
}

/**
 * One transparent drag target. [modifier] positions and sizes it, [testTag]
 * identifies it, and [onDrag] gets each drag delta in px.
 */
@Composable
private fun ResizerDragHandle(
    modifier: Modifier,
    testTag: String,
    onDrag: (dragX: Float, dragY: Float) -> Unit,
) {
    val latestOnDrag by rememberUpdatedState(onDrag)
    Box(
        modifier = modifier
            .testTag(testTag)
            .pointerInput(Unit) {
                detectDragGestures { _, drag -> latestOnDrag(drag.x, drag.y) }
            },
    )
}
