package io.scottmckenzie.brick.resizer.impl

import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType

// Turns a resizer handle drag into new geometry or grid weights. A drag only
// changes what its handle touches, and stops at a limit instead of pushing
// anything else. Drag amounts are fractions, positive toward the right and
// toward the screen bottom.
internal object ResizerDrag {

    enum class Edge { TOP, BOTTOM, LEFT, RIGHT }

    // [geometry] with [edges] dragged by [dx] / [dy] fractions of the screen.
    fun edges(geometry: GeometryType, edges: Set<Edge>, dx: Float, dy: Float): GeometryType {
        var (left, width, height, lift) = GeometryRules.clamp(geometry)
        if (Edge.LEFT in edges) {
            val right = left + width
            left = (left + dx).within(0f, right - GeometryRules.MIN_WIDTH)
            width = right - left
        }
        if (Edge.RIGHT in edges) {
            width = (width + dx).within(GeometryRules.MIN_WIDTH, 1f - left)
        }
        if (Edge.TOP in edges) {
            height = (height - dy).within(GeometryRules.MIN_HEIGHT, GeometryRules.MAX_HEIGHT_PLUS_LIFT - lift)
        }
        if (Edge.BOTTOM in edges) {
            val top = lift + height
            lift = (lift - dy).within(0f, top - GeometryRules.MIN_HEIGHT)
            height = top - lift
        }
        return GeometryType(left = left, width = width, height = height, lift = lift)
    }

    // [geometry] moved by [dx] / [dy] fractions of the screen, keeping its size.
    fun move(geometry: GeometryType, dx: Float, dy: Float): GeometryType {
        val g = GeometryRules.clamp(geometry)
        return g.copy(
            left = (g.left + dx).within(0f, 1f - g.width),
            lift = (g.lift - dy).within(0f, GeometryRules.MAX_HEIGHT_PLUS_LIFT - g.height),
        )
    }

    // [weights] with the border after row [row] and the border after column
    // [col] dragged by [dx] / [dy] fractions of the keyboard body. A null
    // index leaves that direction alone.
    fun borders(weights: GridWeightsType, row: Int?, col: Int?, dx: Float, dy: Float): GridWeightsType {
        val w = GridWeightsRules.clamp(weights)
        return GridWeightsType(
            rowWeights = if (row == null) w.rowWeights else shift(w.rowWeights, row, dy),
            colWeights = if (col == null) w.colWeights else shift(w.colWeights, col, dx),
        )
    }

    // Moves [delta] of weight from the cell after border [index] to the cell
    // before it, keeping both at least the minimum weight.
    private fun shift(weights: List<Float>, index: Int, delta: Float): List<Float> {
        val pair = weights[index] + weights[index + 1]
        val first = (weights[index] + delta).within(GridWeightsRules.MIN_WEIGHT, pair - GridWeightsRules.MIN_WEIGHT)
        return weights.toMutableList().apply {
            this[index] = first
            this[index + 1] = pair - first
        }
    }

    // Like coerceIn, but never throws when float error puts [min] a hair above
    // [max]; [min] wins.
    private fun Float.within(min: Float, max: Float): Float = coerceAtMost(max).coerceAtLeast(min)
}
