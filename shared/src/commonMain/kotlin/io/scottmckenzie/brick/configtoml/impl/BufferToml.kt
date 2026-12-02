package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.localization.Strings

// A layout's buffer table: `view = [ [ startRow, startCol ], [ endRow, endCol ] ]`.
internal object BufferToml {
    // Null when the table has no view.
    fun read(table: TomlValue.Table): LayoutBufferType? {
        table.requireOnly(setOf("view"))
        val view = table["view"] ?: return null
        val cells = view.asItems()
        if (cells.size != 2) view.fail(Strings.toml_buffer_cells)
        val (start, end) = cells.map { cell ->
            val numbers = cell.asItems()
            if (numbers.size != 2) cell.fail(Strings.toml_buffer_cell)
            CellPositionType(numbers[0].asInt(), numbers[1].asInt())
        }
        return LayoutBufferType(start, end)
    }

    fun write(path: String, buffer: LayoutBufferType): String {
        val (start, end) = buffer
        return TomlWriter.table(path, listOf(
            "view = [ [ ${start.row}, ${start.col} ], [ ${end.row}, ${end.col} ] ]",
        ))
    }
}
