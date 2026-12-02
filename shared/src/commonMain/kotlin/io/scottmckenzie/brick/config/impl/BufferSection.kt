package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

internal object BufferSection {
    // Why [buffer] is not a box of a [rowCount] x [colCount] grid, or
    // null when it is.
    fun problem(buffer: LayoutBufferType, rowCount: Int, colCount: Int): DisplayText? {
        val (start, end) = buffer
        val shown = "[[${start.row},${start.col}],[${end.row},${end.col}]]"
        return when {
            start.row > end.row || start.col > end.col ->
                DisplayText.Resource(Strings.config_buffer_unordered, listOf(shown))
            start.row < 0 || start.col < 0 || end.row >= rowCount || end.col >= colCount ->
                DisplayText.Resource(Strings.config_buffer_out_of_bounds, listOf(rowCount, colCount, shown))
            else -> null
        }
    }
}
