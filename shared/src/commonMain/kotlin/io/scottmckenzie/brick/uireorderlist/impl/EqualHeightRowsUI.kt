package io.scottmckenzie.brick.uireorderlist.impl

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints

// Stacks its children top to bottom, each as tall as the tallest one, so row
// n always starts at n times the row height. Reports that height, in pixels,
// through [onRowHeight].
@Composable
internal fun EqualHeightRowsUI(
    onRowHeight: (Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val rowHeight = measurables.maxOfOrNull { it.maxIntrinsicHeight(width) } ?: 0
        val placeables = measurables.map { it.measure(Constraints.fixed(width, rowHeight)) }
        onRowHeight(rowHeight.toFloat())
        layout(width, rowHeight * placeables.size) {
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(0, index * rowHeight)
            }
        }
    }
}
