package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GridDraftTest {

    // A 2x2 grid of empty cells with an even weight distribution -- the
    // starting point for most cases below.
    private fun draft2x2() = GridDraft(
        cells = List(2) { List(2) { PartialKeyCellType() } },
        gridWeights = ConfigDefaults.gridWeights(2, 2),
    )

    // A distinguishable cell, so swap tests can tell one cell from another.
    private fun brick(name: String) = PartialKeyCellType(
        gestures = mapOf(emptyList<DirectionType>() to PartialKeybindingType(name, ImeCommandType.Insert(name))),
        label = name,
    )

    private fun assertSumsToOne(weights: List<Float>) {
        assertEquals(1f, weights.sum(), absoluteTolerance = 0.001f)
    }

    // --- row tests ---

    @Test fun `addRow appends one row with the same column count`() {
        val result = draft2x2().addRow()
        assertEquals(3, result.cells.size)
        assertEquals(2, result.cells.last().size)
        assertTrue(result.cells.last().all { it == PartialKeyCellType() })
    }

    @Test fun `addRow adds one row weight and keeps the weights normalised`() {
        val result = draft2x2().addRow()
        assertEquals(3, result.gridWeights.rowWeights.size)
        assertSumsToOne(result.gridWeights.rowWeights)
    }

    @Test fun `addRow clears the selection`() {
        val result = draft2x2().copy(selected = CellPositionType(0, 0)).addRow()
        assertNull(result.selected)
    }

    @Test fun `removeRow drops the last row and its weight`() {
        val result = draft2x2().removeRow()
        assertEquals(1, result.cells.size)
        assertEquals(1, result.gridWeights.rowWeights.size)
    }

    @Test fun `removeRow on a single-row grid returns the draft unchanged`() {
        val single = GridDraft(
            cells = listOf(listOf(PartialKeyCellType(), PartialKeyCellType())),
            gridWeights = ConfigDefaults.gridWeights(1, 2),
            selected = CellPositionType(0, 1),
        )
        val result = single.removeRow()
        assertEquals(single, result)
        assertEquals(CellPositionType(0, 1), result.selected)
    }

    // --- column tests ---

    @Test fun `addCol appends one cell to every row`() {
        val result = draft2x2().addCol()
        assertTrue(result.cells.all { it.size == 3 })
    }

    @Test fun `addCol adds one column weight and keeps the weights normalised`() {
        val result = draft2x2().addCol()
        assertEquals(3, result.gridWeights.colWeights.size)
        assertSumsToOne(result.gridWeights.colWeights)
    }

    @Test fun `removeCol drops the last cell from every row and its weight`() {
        val result = draft2x2().removeCol()
        assertTrue(result.cells.all { it.size == 1 })
        assertEquals(1, result.gridWeights.colWeights.size)
    }

    @Test fun `removeCol on a single-column grid returns the draft unchanged`() {
        val single = GridDraft(
            cells = listOf(listOf(PartialKeyCellType()), listOf(PartialKeyCellType())),
            gridWeights = ConfigDefaults.gridWeights(2, 1),
            selected = CellPositionType(1, 0),
        )
        val result = single.removeCol()
        assertEquals(single, result)
    }

    // --- tap rule tests ---

    @Test fun `tapping with nothing selected selects that cell and leaves cells alone`() {
        val start = draft2x2()
        val result = start.tap(CellPositionType(0, 1))
        assertEquals(CellPositionType(0, 1), result.selected)
        assertEquals(start.cells, result.cells)
    }

    @Test fun `tapping the already-selected cell clears the selection and leaves cells alone`() {
        val start = draft2x2().copy(selected = CellPositionType(0, 1))
        val result = start.tap(CellPositionType(0, 1))
        assertNull(result.selected)
        assertEquals(start.cells, result.cells)
    }

    @Test fun `tapping a different cell swaps the two cells and clears the selection`() {
        val start = GridDraft(
            cells = listOf(
                listOf(brick("A"), PartialKeyCellType()),
                listOf(PartialKeyCellType(), brick("B")),
            ),
            gridWeights = ConfigDefaults.gridWeights(2, 2),
            selected = CellPositionType(0, 0),
        )
        val result = start.tap(CellPositionType(1, 1))
        assertEquals(brick("B"), result.cells[0][0])
        assertEquals(brick("A"), result.cells[1][1])
        assertNull(result.selected)
    }

    @Test fun `a swap leaves every other cell untouched`() {
        val start = GridDraft(
            cells = listOf(
                listOf(brick("A"), brick("keep-01")),
                listOf(brick("keep-10"), brick("B")),
            ),
            gridWeights = ConfigDefaults.gridWeights(2, 2),
            selected = CellPositionType(0, 0),
        )
        val result = start.tap(CellPositionType(1, 1))
        assertEquals(brick("keep-01"), result.cells[0][1])
        assertEquals(brick("keep-10"), result.cells[1][0])
    }
}
