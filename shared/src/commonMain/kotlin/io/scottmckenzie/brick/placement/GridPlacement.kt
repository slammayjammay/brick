package io.scottmckenzie.brick.placement

import kotlin.math.roundToInt

private const val OUTER_BORDER_DP = 2f
private const val INNER_BORDER_DP = 2f

/**
 * Where the cells of a [rowCount] x [colCount] key grid go inside a
 * [bodyWidth] x [bodyHeight] keyboard body, measured from the body's top-left
 * corner. A border runs around the cells and between them; the cells share
 * the rest of the body.
 *
 * Only the first [rowCount] of [rowWeights] are used, and each row gets its
 * weight's share of their sum. Columns work the same way.
 *
 * Sizes are in dp. To work in px, pass sizes in px and the screen's density
 * as [density]. Border widths are rounded to whole units.
 */
class GridPlacement(
    bodyWidth: Float,
    bodyHeight: Float,
    rowCount: Int,
    colCount: Int,
    rowWeights: List<Float>,
    colWeights: List<Float>,
    density: Float = 1f,
) {
    private val outerBorder = (OUTER_BORDER_DP * density).roundToInt().toFloat()
    private val innerBorder = (INNER_BORDER_DP * density).roundToInt().toFloat()
    private val rows = Track(bodyHeight, rowWeights.take(rowCount))
    private val cols = Track(bodyWidth, colWeights.take(colCount))

    fun cell(row: Int, col: Int): GridRectType = box(row, col, row, col)

    /**
     * The block of cells from ([startRow], [startCol]) to ([endRow], [endCol]),
     * with the borders inside it.
     */
    fun box(startRow: Int, startCol: Int, endRow: Int, endCol: Int): GridRectType = GridRectType(
        left = cols.start(startCol),
        top = rows.start(startRow),
        right = cols.end(endCol),
        bottom = rows.end(endRow),
    )

    // The cells along one side of the grid: rows down its height, or
    // columns across its width.
    private inner class Track(length: Float, private val weights: List<Float>) {
        private val total = weights.sum()
        private val cellSpace =
            (length - 2 * outerBorder - (weights.size - 1).coerceAtLeast(0) * innerBorder).coerceAtLeast(0f)

        fun start(i: Int): Float = outerBorder + weights.take(i).sum() / total * cellSpace + i * innerBorder

        fun end(i: Int): Float = start(i) + weights[i] / total * cellSpace
    }
}
