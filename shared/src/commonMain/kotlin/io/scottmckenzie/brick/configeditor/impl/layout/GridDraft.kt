package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutCellsType

// What the grid screen holds: the cells, the row/column sizes that go with
// them, and the cell tapped first as the source of a swap, if any.
// Precise sizing is left to the geometry dialog.
internal data class GridDraft(
    val cells: PartialLayoutCellsType,
    val gridWeights: GridWeightsType,
    val selected: CellPositionType? = null,
) {
    // 1 for an empty grid, so add/remove stay sane.
    val colCount: Int get() = cells.firstOrNull()?.size ?: 1

    // Appends a row of empty cells at the bottom with an even share of the
    // enlarged grid. The existing rows keep their sizes relative to each other.
    fun addRow(): GridDraft {
        val share = 1f / (gridWeights.rowWeights.size + 1)
        return copy(
            cells = cells + listOf(List(colCount) { PartialKeyCellType() }),
            gridWeights = GridWeightsRules.clamp(gridWeights.copy(rowWeights = gridWeights.rowWeights + share)),
            selected = null,
        )
    }

    // Drops the last row and whatever was bound in it. The last remaining row
    // is never removed.
    fun removeRow(): GridDraft {
        if (cells.size <= 1) return this
        return copy(
            cells = cells.dropLast(1),
            gridWeights = GridWeightsRules.clamp(gridWeights.copy(rowWeights = gridWeights.rowWeights.dropLast(1))),
            selected = null,
        )
    }

    // Appends an empty cell to the end of every row. See addRow for the sizes.
    fun addCol(): GridDraft {
        val share = 1f / (gridWeights.colWeights.size + 1)
        return copy(
            cells = cells.map { it + PartialKeyCellType() },
            gridWeights = GridWeightsRules.clamp(gridWeights.copy(colWeights = gridWeights.colWeights + share)),
            selected = null,
        )
    }

    // Drops the last column from every row. The last remaining column is
    // never removed.
    fun removeCol(): GridDraft {
        if (colCount <= 1) return this
        return copy(
            cells = cells.map { it.dropLast(1) },
            gridWeights = GridWeightsRules.clamp(gridWeights.copy(colWeights = gridWeights.colWeights.dropLast(1))),
            selected = null,
        )
    }

    // With nothing selected, selects [cell]. Tapping the selected cell again
    // clears the selection. Tapping another cell swaps the two and clears it.
    fun tap(cell: CellPositionType): GridDraft {
        val current = selected
        return when (current) {
            null -> copy(selected = cell)
            cell -> copy(selected = null)
            else -> {
                val swapped = cells.map { it.toMutableList() }
                swapped[current.row][current.col] = cells[cell.row][cell.col]
                swapped[cell.row][cell.col] = cells[current.row][current.col]
                copy(cells = swapped.map { it.toList() }, selected = null)
            }
        }
    }
}
