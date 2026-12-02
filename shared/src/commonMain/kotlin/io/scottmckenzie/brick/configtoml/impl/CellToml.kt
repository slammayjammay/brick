package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutCellsType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.localization.Strings

// A layout's cells table: cell names like r1c2, each cell's gesture keys like
// down_up, and the binding under each gesture key.
internal object CellToml {
    private val CELL_KEY_RE = Regex("""^r(\d+)c(\d+)$""")

    private val DIRECTION_NAMES = mapOf(
        "up" to DirectionType.Up,
        "right" to DirectionType.Right,
        "down" to DirectionType.Down,
        "left" to DirectionType.Left,
        "hold" to DirectionType.Hold,
    )

    private val CELL_KEYS = setOf("name", "label")

    private val BINDING_KEYS = setOf("label", "command", "repeat")

    fun cellKey(cell: CellPositionType): String = "r${cell.row}c${cell.col}"

    // Null when [key] is not a cell name, or its numbers do not fit an Int.
    fun readCellKey(key: String): CellPositionType? {
        val match = CELL_KEY_RE.matchEntire(key) ?: return null
        val row = match.groupValues[1].toIntOrNull() ?: return null
        val col = match.groupValues[2].toIntOrNull() ?: return null
        return CellPositionType(row, col)
    }

    fun gestureKey(gesture: GestureType): String =
        if (gesture.isEmpty()) "center"
        else gesture.joinToString("_") { direction -> DIRECTION_NAMES.entries.first { it.value == direction }.key }

    // A leading "center_" is allowed and ignored.
    fun readGestureKey(key: String): GestureType? {
        if (key == "center") return emptyList()
        val parts = key.split("_")
        val start = if (parts.first() == "center") 1 else 0
        return parts.drop(start).map { part -> DIRECTION_NAMES[part] ?: return null }
    }


    // The grid is as big as the furthest cell named.
    fun readGrid(table: TomlValue.Table): PartialLayoutCellsType {
        val cells = table.keys.associate { key ->
            val value = table[key]!!
            val cell = readCellKey(key) ?: value.fail(Strings.toml_cell_name_invalid)
            cell to readCell(value.asTable())
        }
        if (cells.isEmpty()) return emptyList()
        val maxRow = cells.keys.maxOf { it.row }
        val maxCol = cells.keys.maxOf { it.col }
        return (0..maxRow).map { row ->
            (0..maxCol).map { col -> cells[CellPositionType(row, col)] ?: PartialKeyCellType() }
        }
    }

    fun writeGrid(layout: String, cells: PartialLayoutCellsType): List<String> {
        val sections = mutableListOf<String>()
        var maxRow = -1
        var maxCol = -1
        cells.forEachIndexed { row, rowCells ->
            rowCells.forEachIndexed { col, cell ->
                if (!cell.isBlank) {
                    sections += writeCell(TomlPaths.cell(layout, CellPositionType(row, col)), cell)
                    maxRow = maxOf(maxRow, row)
                    maxCol = maxOf(maxCol, col)
                }
            }
        }
        // Trailing blank rows and columns need one bare cell table to keep
        // the grid's size.
        val rows = cells.size
        val cols = cells.firstOrNull()?.size ?: 0
        if (rows > 0 && cols > 0 && (maxRow < rows - 1 || maxCol < cols - 1)) {
            sections += "[${TomlPaths.cell(layout, CellPositionType(rows - 1, cols - 1))}]"
        }
        return sections
    }

    private fun readCell(table: TomlValue.Table): PartialKeyCellType {
        val name = table["name"]?.asText()
        val label = table["label"]?.asText()
        val gestures = mutableMapOf<GestureType, PartialKeybindingType>()
        for (key in table.keys) {
            if (key in CELL_KEYS) continue
            val value = table[key]!!
            val gesture = readGestureKey(key) ?: value.fail(Strings.toml_gesture_key_invalid)
            // `up` and `center_up` are the same gesture.
            if (gesture in gestures) value.fail(Strings.toml_gesture_repeated)
            gestures[gesture] = readBinding(value)
        }
        return PartialKeyCellType(gestures, label, name)
    }

    private fun writeCell(path: String, cell: PartialKeyCellType): String {
        val entries = listOfNotNull(
            cell.name?.let { "name = ${TomlWriter.string(it)}" },
            cell.label?.let { "label = ${TomlWriter.string(it)}" },
        ) +
            cell.gestures.map { (gesture, binding) -> "${gestureKey(gesture)} = ${writeBinding(binding)}" }
        return TomlWriter.table(path, entries)
    }

    private fun readBinding(value: TomlValue): PartialKeybindingType = when (value) {
        is TomlValue.Text -> PartialKeybindingType(defaultLabel(value.value), CommandToml.read(value))
        is TomlValue.Items -> PartialKeybindingType("", BrickCommandSequenceType(CommandToml.readList(value)))
        is TomlValue.Table -> {
            value.requireOnly(BINDING_KEYS)
            val label = value["label"]?.asText()
            val repeat = value["repeat"]?.let { repeat ->
                if (repeat is TomlValue.Table) RepeatToml.FIELDS.read(repeat)
                else if (repeat.asBool()) PartialRepeatType() else null
            }
            val binding = when (val command = value["command"]) {
                is TomlValue.Items ->
                    PartialKeybindingType(label ?: "", BrickCommandSequenceType(CommandToml.readList(command)))
                null -> PartialKeybindingType(label ?: "", ImeCommandType.Insert(""))
                else -> PartialKeybindingType(label ?: defaultLabel(command.asText()), CommandToml.read(command))
            }
            binding.copy(repeat = repeat)
        }
        else -> value.fail(Strings.toml_binding_invalid)
    }

    private fun writeBinding(binding: PartialKeybindingType): String {
        val command = when (val action = binding.action) {
            is BrickCommandSequenceType -> CommandToml.writeList(action.commands)
            is BrickCommandType -> CommandToml.write(action)
        }
        val labelIsDefault = binding.label == defaultLabel(binding.action)
        if (binding.repeat == null && labelIsDefault) return command
        val entries = listOfNotNull(
            if (labelIsDefault) null else "label = ${TomlWriter.string(binding.label)}",
            "command = $command",
            binding.repeat?.let { repeat ->
                "repeat = " + if (repeat == PartialRepeatType()) "true" else RepeatToml.FIELDS.inline(repeat)
            },
        )
        return "{ " + entries.joinToString(", ") + " }"
    }

    // Text that is not a command labels itself; everything else has no label
    // unless one is given.
    private fun defaultLabel(text: String): String = if (CommandText.isCommand(text)) "" else text

    private fun defaultLabel(action: BrickCommandOrSequenceType): String = when (action) {
        is BrickCommandSequenceType -> ""
        is BrickCommandType -> defaultLabel(CommandText.emit(action))
    }
}
