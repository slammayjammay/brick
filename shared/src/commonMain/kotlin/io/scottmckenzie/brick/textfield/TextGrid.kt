package io.scottmckenzie.brick.textfield

import io.scottmckenzie.brick.textfield.impl.TextGridRowType
import kotlin.math.roundToInt

// [text] laid out one grapheme per cell: a row per line, a column per
// grapheme. A carriage return right before a line feed is part of the line
// break. There is always at least one row.
internal class TextGrid(val text: String) {
    private val rows: List<TextGridRowType> = textGridRows(text)

    val height: Int get() = rows.size

    // Columns in the longest row.
    val width: Int = rows.maxOf { it.cellStarts.size }

    fun rowWidth(row: Int): Int = rows[row].cellStarts.size

    // The cell a caret at [offset] sits at the left edge of. An offset inside
    // a grapheme counts as just past it.
    fun cellForOffset(offset: Int): GridCellType {
        val clamped = offset.coerceIn(0, rows.last().end)
        val row = rows.indexOfLast { it.start <= clamped }
        return GridCellType(row, rows[row].cellStarts.count { it < clamped })
    }

    // The offset of a caret at the left edge of [cell], pulled into the grid.
    // A column past a row's end is the row's end.
    fun offsetForCell(cell: GridCellType): Int {
        val row = rows[cell.row.coerceIn(0, rows.lastIndex)]
        val col = cell.col.coerceIn(0, row.cellStarts.size)
        return row.cellStarts.getOrElse(col) { row.end }
    }

    fun cellText(row: Int, col: Int): String {
        val cells = rows[row]
        return text.substring(cells.cellStarts[col], cells.cellStarts.getOrElse(col + 1) { cells.end })
    }

    fun pointForOffset(offset: Int): GridPointType {
        val cell = cellForOffset(offset)
        return GridPointType(cell.row.toFloat(), cell.col.toFloat())
    }

    // The offset of the caret nearest [point], pulled into the grid.
    fun offsetForPoint(point: GridPointType): Int =
        offsetForCell(GridCellType(point.row.roundToInt(), point.col.roundToInt()))

    // [point] pulled between the first and last row, and between the start
    // and end of the row it is nearest.
    fun pullIntoText(point: GridPointType): GridPointType {
        val row = point.row.coerceIn(0f, rows.lastIndex.toFloat())
        return GridPointType(row, point.col.coerceIn(0f, rowWidth(row.roundToInt()).toFloat()))
    }

    // One span per row in [within] that the range touches: the first row
    // starts at the range start, the last ends at the range end, and rows
    // between are filled whole. Rows the range covers none of get no span.
    // Each end counts as on the row it is nearest. The range may be given in
    // either direction.
    fun selectionSpans(start: GridPointType, end: GridPointType, within: IntRange = rows.indices): List<GridSpanType> {
        val (from, to) = listOf(start, end).sortedWith(compareBy({ it.row.roundToInt() }, { it.col }))
        val fromRow = from.row.roundToInt()
        val toRow = to.row.roundToInt()
        return (maxOf(fromRow, within.first)..minOf(toRow, within.last)).mapNotNull { row ->
            val startCol = if (row == fromRow) from.col else 0f
            val endCol = if (row == toRow) to.col else rowWidth(row).toFloat()
            if (endCol > startCol) GridSpanType(row, startCol, endCol) else null
        }
    }
}

private fun textGridRows(text: CharSequence): List<TextGridRowType> {
    val rows = mutableListOf<TextGridRowType>()
    var lineStart = 0
    while (true) {
        val lineFeed = text.indexOf('\n', lineStart)
        val lineEnd = if (lineFeed == -1) text.length else lineFeed
        val contentEnd = if (lineEnd > lineStart && lineFeed != -1 && text[lineEnd - 1] == '\r') {
            lineEnd - 1
        } else {
            lineEnd
        }
        val cellStarts = mutableListOf<Int>()
        var i = lineStart
        while (i < contentEnd) {
            cellStarts += i
            // A grapheme can join across the line break (a trailing zero width
            // joiner does), so it is cut at the line's end.
            i = minOf(Graphemes.nextBoundary(text, i), contentEnd)
        }
        rows += TextGridRowType(lineStart, cellStarts, contentEnd)
        if (lineFeed == -1) return rows
        lineStart = lineFeed + 1
    }
}
