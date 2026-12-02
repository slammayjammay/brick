package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigPlaceType
import io.scottmckenzie.brick.config.ConfigProblemType
import io.scottmckenzie.brick.config.KeyCellType
import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.config.LayoutCellsType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutCellsType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.gesture.GestureSetType
import io.scottmckenzie.brick.gesture.RepeatType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

internal object CellsSection {
    // Why [cells] are not a grid with at least one key, or null when they are.
    fun gridProblem(cells: PartialLayoutCellsType): DisplayText? = when {
        cells.isEmpty() || cells.first().isEmpty() -> DisplayText.Resource(Strings.config_layout_no_cells)
        cells.any { it.size != cells.first().size } -> DisplayText.Resource(Strings.config_layout_rows_uneven)
        else -> null
    }

    // The first binding in [layout] that is not allowed, or null.
    fun bindingProblem(layout: PartialLayoutType): ConfigProblemType? =
        layout.cells.withIndex().firstNotNullOfOrNull { (row, rowCells) ->
            rowCells.withIndex().firstNotNullOfOrNull { (col, cell) ->
                bindingProblem(layout.name, row, col, cell)
            }
        }

    private fun bindingProblem(layout: String, row: Int, col: Int, cell: PartialKeyCellType): ConfigProblemType? {
        val gestures = GestureSetType(cell.gestures.keys)
        return cell.gestures.entries.firstNotNullOfOrNull { (gesture, binding) ->
            val repeat = binding.repeat
            val message = KeyPressSection.repeatProblem(repeat)
                ?: if (repeat != null && gestures.continuesIntoHold(gesture)) {
                    DisplayText.Resource(Strings.config_binding_repeat_hold)
                } else {
                    null
                }
            message?.let { ConfigProblemType(ConfigPlaceType.Binding(layout, row, col, gesture), it) }
        }
    }

    // [cells] with every value filled in. A repeat takes what it leaves out
    // from [layoutRepeat].
    fun resolve(cells: PartialLayoutCellsType, layoutRepeat: RepeatType): LayoutCellsType =
        cells.map { row -> row.map { resolve(it, layoutRepeat) } }

    private fun resolve(cell: PartialKeyCellType, layoutRepeat: RepeatType): KeyCellType = KeyCellType(
        gestures = cell.gestures.mapValues { (_, binding) ->
            KeybindingType(
                label = binding.label,
                action = binding.action,
                repeat = binding.repeat?.let { KeyPressSection.resolveRepeat(it, layoutRepeat) },
            )
        },
        label = cell.label,
    )
}
