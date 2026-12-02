package io.scottmckenzie.brick.placement

import kotlin.test.Test
import kotlin.test.assertEquals

// Outer and inner borders are both 2dp. Each body size below is picked so
// the space left for cells after the borders is a round number.
class GridPlacementTest {

    private fun assertRect(expected: GridRectType, actual: GridRectType) {
        assertEquals(expected.left, actual.left, 0.01f, "left")
        assertEquals(expected.top, actual.top, 0.01f, "top")
        assertEquals(expected.right, actual.right, 0.01f, "right")
        assertEquals(expected.bottom, actual.bottom, 0.01f, "bottom")
    }

    // 3x3 even grid, 308x308 body: 308 - 2*2 outer - 2*2 inner = 300 for
    // cells, so each cell is 100x100.
    private val evenGrid = GridPlacement(
        bodyWidth = 308f,
        bodyHeight = 308f,
        rowCount = 3,
        colCount = 3,
        rowWeights = List(3) { 1f / 3 },
        colWeights = List(3) { 1f / 3 },
    )

    @Test fun `top-left cell starts just inside the outer border`() {
        assertRect(GridRectType(left = 2f, top = 2f, right = 102f, bottom = 102f), evenGrid.cell(0, 0))
    }

    @Test fun `bottom-right cell ends just inside the outer border`() {
        assertRect(GridRectType(left = 206f, top = 206f, right = 306f, bottom = 306f), evenGrid.cell(2, 2))
    }

    @Test fun `box spanning two cells includes the border between them`() {
        // 100 + 2 border + 100
        assertRect(GridRectType(left = 2f, top = 2f, right = 204f, bottom = 102f), evenGrid.box(0, 0, 0, 1))
    }

    @Test fun `uneven row and column weights`() {
        // 206 wide: 206 - 2*2 outer - 1*2 inner = 200 for cells, split 80/120.
        // 106 tall: 106 - 2*2 outer - 1*2 inner = 100 for cells, split 25/75.
        val grid = GridPlacement(
            bodyWidth = 206f,
            bodyHeight = 106f,
            rowCount = 2,
            colCount = 2,
            rowWeights = listOf(0.25f, 0.75f),
            colWeights = listOf(0.4f, 0.6f),
        )
        // top = 2 outer + 25 + 2 inner, left = 2 outer + 80 + 2 inner
        assertRect(GridRectType(left = 84f, top = 29f, right = 204f, bottom = 104f), grid.cell(1, 1))
    }

    @Test fun `weights past the grid are ignored and the rest share all the space`() {
        // 2 columns from weights [1, 1, 2]: the 2 is ignored, so each column
        // gets half of 206 - 2*2 outer - 1*2 inner = 200.
        val grid = GridPlacement(
            bodyWidth = 206f,
            bodyHeight = 104f,
            rowCount = 1,
            colCount = 2,
            rowWeights = listOf(1f),
            colWeights = listOf(1f, 1f, 2f),
        )
        assertRect(GridRectType(left = 104f, top = 2f, right = 204f, bottom = 102f), grid.cell(0, 1))
    }

    @Test fun `in px, border widths are rounded to whole px`() {
        // 2dp at density 1.25 is 2.5px, rounded to 3px.
        val grid = GridPlacement(
            bodyWidth = 100f,
            bodyHeight = 100f,
            rowCount = 1,
            colCount = 1,
            rowWeights = listOf(1f),
            colWeights = listOf(1f),
            density = 1.25f,
        )
        assertRect(GridRectType(left = 3f, top = 3f, right = 97f, bottom = 97f), grid.cell(0, 0))
    }
}
