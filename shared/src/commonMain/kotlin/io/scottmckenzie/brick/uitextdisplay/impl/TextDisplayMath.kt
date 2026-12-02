package io.scottmckenzie.brick.uitextdisplay.impl

import io.scottmckenzie.brick.textfield.GridPointType

// Scroll is the grid point at the viewport's top-left, in cells. A caret at a
// point takes no columns and one row.
internal object TextDisplayMath {

    // Moves [scroll] just enough to keep [moving] in view, and [fixed] too
    // when both fit. The fixed end's column only counts when its row is in
    // view.
    // With [clamp], never scrolls before the grid's start or further than
    // needed to show its end.
    fun follow(
        scroll: GridPointType,
        fixed: GridPointType,
        moving: GridPointType,
        viewportCols: Float,
        viewportRows: Float,
        gridCols: Int,
        gridRows: Int,
        clamp: Boolean,
    ): GridPointType {
        val row = scrollToKeepVisible(scroll.row, moving.row, fixed.row, 1f, viewportRows, gridRows.toFloat(), clamp)
        val fixedRowVisible = fixed.row >= row && fixed.row + 1f <= row + viewportRows
        val col = scrollToKeepVisible(
            scroll = scroll.col,
            target = moving.col,
            other = if (fixedRowVisible) fixed.col else moving.col,
            extent = 0f,
            viewport = viewportCols,
            content = gridCols.toFloat(),
            clamp = clamp,
        )
        return GridPointType(row, col)
    }

    // The scroll along one axis that keeps [target], [extent] long, inside a
    // viewport [viewport] long, and [other] too when the span between them
    // fits. When it fits, scroll moves as little as possible. When it does
    // not, [target] sits at the edge facing away from [other]. With [clamp],
    // scroll stays between 0 and where the content's end meets the viewport's
    // end.
    fun scrollToKeepVisible(
        scroll: Float,
        target: Float,
        other: Float,
        extent: Float,
        viewport: Float,
        content: Float,
        clamp: Boolean,
    ): Float {
        val maxScroll = (content - viewport).coerceAtLeast(0f)
        fun bound(value: Float) = if (clamp) value.coerceIn(0f, maxScroll) else value
        val first = minOf(target, other)
        val last = maxOf(target, other) + extent
        val next = if (last - first <= viewport) {
            moveToShow(bound(scroll), first, last, viewport)
        } else if (target > other) {
            target + extent - viewport
        } else {
            target
        }
        return bound(next)
    }

    // The scroll that puts a caret at [point] in the middle of the viewport.
    fun center(point: GridPointType, viewportCols: Float, viewportRows: Float) = GridPointType(
        row = point.row + 0.5f - viewportRows / 2f,
        col = point.col - viewportCols / 2f,
    )

    // Moves [scroll] just enough to bring a caret at [point] into view, with
    // no limit on where scroll ends up.
    fun reveal(scroll: GridPointType, point: GridPointType, viewportCols: Float, viewportRows: Float) = GridPointType(
        row = moveToShow(scroll.row, point.row, point.row + 1f, viewportRows),
        col = moveToShow(scroll.col, point.col, point.col, viewportCols),
    )

    // [scroll] moved against a drag of [cols] by [rows], so the text follows
    // the finger. The grid point under [spot], a point on screen relative to
    // scroll, stays between the first and last row and within the widest row.
    fun drag(
        scroll: GridPointType,
        cols: Float,
        rows: Float,
        spot: GridPointType,
        gridCols: Int,
        gridRows: Int,
    ): GridPointType = GridPointType(
        row = (scroll.row - rows).coerceIn(-spot.row, gridRows - 1 - spot.row),
        col = (scroll.col - cols).coerceIn(-spot.col, gridCols - spot.col),
    )

    // [next] held so at least one cell of the grid stays in view, or the whole
    // viewport stays over the grid when it is smaller than a cell. The grid
    // spans its rows and its widest row, and is at least one column wide. When
    // [scroll] is already outside that, [next] is only kept from going further
    // out than [scroll].
    fun holdTextInView(
        scroll: GridPointType,
        next: GridPointType,
        viewportCols: Float,
        viewportRows: Float,
        gridCols: Int,
        gridRows: Int,
    ): GridPointType {
        fun hold(from: Float, to: Float, viewport: Float, content: Float): Float {
            val overlap = minOf(1f, viewport)
            return to.coerceIn(minOf(overlap - viewport, from), maxOf(content - overlap, from))
        }
        return GridPointType(
            row = hold(scroll.row, next.row, viewportRows, gridRows.toFloat()),
            col = hold(scroll.col, next.col, viewportCols, maxOf(gridCols, 1).toFloat()),
        )
    }

    // Moves [scroll] as little as possible to show [first] to [last] in a
    // viewport [viewport] long, keeping [first] in view when both do not fit.
    private fun moveToShow(scroll: Float, first: Float, last: Float, viewport: Float): Float {
        var next = scroll
        if (last > next + viewport) next = last - viewport
        if (first < next) next = first
        return next
    }
}
