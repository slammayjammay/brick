package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigResolverBufferTest {

    private val rows = 3
    private val cols = 4

    private fun view(startRow: Int, startCol: Int, endRow: Int, endCol: Int) = LayoutBufferType(
        CellPositionType(startRow, startCol),
        CellPositionType(endRow, endCol),
    )

    // The result of resolving a [rows] x [cols] layout with [buffer].
    private fun resolve(buffer: LayoutBufferType?): LayoutResolveResultType =
        ConfigResolver.resolveLayout(
            PartialLayoutType(
                name = "a",
                cells = List(rows) { List(cols) { PartialKeyCellType() } },
                buffer = buffer,
            ),
            PartialLayoutConfigType(),
        )

    private fun assertAllowed(buffer: LayoutBufferType?) {
        val resolved = resolve(buffer) as? LayoutResolveResultType.Resolved
            ?: throw AssertionError("not allowed: $buffer, got ${resolve(buffer)}")
        assertEquals(buffer, resolved.layout.buffer)
    }

    private fun assertProblem(message: DisplayText, buffer: LayoutBufferType) {
        assertEquals(
            LayoutResolveResultType.Failed(ConfigProblemType(ConfigPlaceType.Layout("a", null), message)),
            resolve(buffer),
        )
    }

    private fun outOfBounds(shown: String) = DisplayText.Resource("config_buffer_out_of_bounds", listOf(rows, cols, shown))

    private fun notOrdered(shown: String) =
        DisplayText.Resource("config_buffer_unordered", listOf(shown))

    // --- allowed ---

    @Test fun `buffer - no view`() {
        assertAllowed(null)
    }

    @Test fun `buffer - a one cell view`() {
        assertAllowed(view(1, 2, 1, 2))
    }

    @Test fun `buffer - a one cell view in each corner`() {
        assertAllowed(view(0, 0, 0, 0))
        assertAllowed(view(0, cols - 1, 0, cols - 1))
        assertAllowed(view(rows - 1, 0, rows - 1, 0))
        assertAllowed(view(rows - 1, cols - 1, rows - 1, cols - 1))
    }

    @Test fun `buffer - the whole grid`() {
        assertAllowed(view(0, 0, rows - 1, cols - 1))
    }

    @Test fun `buffer - one row and one column`() {
        assertAllowed(view(1, 0, 1, cols - 1))
        assertAllowed(view(0, 2, rows - 1, 2))
    }

    // --- out of bounds ---

    @Test fun `buffer - a negative start row`() {
        assertProblem(outOfBounds("[[-1,0],[1,1]]"), view(-1, 0, 1, 1))
    }

    @Test fun `buffer - a negative start column`() {
        assertProblem(outOfBounds("[[0,-1],[1,1]]"), view(0, -1, 1, 1))
    }

    @Test fun `buffer - an end row one past the grid`() {
        assertProblem(outOfBounds("[[0,0],[3,0]]"), view(0, 0, rows, 0))
    }

    @Test fun `buffer - an end column one past the grid`() {
        assertProblem(outOfBounds("[[0,0],[0,4]]"), view(0, 0, 0, cols))
    }

    @Test fun `buffer - a view wholly past the grid`() {
        assertProblem(outOfBounds("[[5,6],[7,8]]"), view(5, 6, 7, 8))
    }

    @Test fun `buffer - a one cell view just past the grid`() {
        assertProblem(outOfBounds("[[3,0],[3,0]]"), view(rows, 0, rows, 0))
        assertProblem(outOfBounds("[[0,4],[0,4]]"), view(0, cols, 0, cols))
    }

    @Test fun `buffer - the largest and smallest ints do not wrap into the grid`() {
        assertProblem(
            outOfBounds("[[0,0],[${Int.MAX_VALUE},0]]"),
            view(0, 0, Int.MAX_VALUE, 0),
        )
        assertProblem(
            outOfBounds("[[${Int.MIN_VALUE},0],[0,0]]"),
            view(Int.MIN_VALUE, 0, 0, 0),
        )
    }

    // --- not ordered ---

    @Test fun `buffer - a start column past the end column`() {
        assertProblem(notOrdered("[[0,2],[1,1]]"), view(0, 2, 1, 1))
    }

    @Test fun `buffer - a start row past the end row`() {
        assertProblem(notOrdered("[[2,0],[1,1]]"), view(2, 0, 1, 1))
    }

    @Test fun `buffer - start past end in both row and column`() {
        assertProblem(notOrdered("[[2,3],[0,0]]"), view(2, 3, 0, 0))
    }

    @Test fun `buffer - a negative end is out of order before it is out of bounds`() {
        assertProblem(notOrdered("[[0,0],[-1,-1]]"), view(0, 0, -1, -1))
    }

    @Test fun `buffer - out of order is reported before out of bounds`() {
        assertProblem(notOrdered("[[5,0],[4,0]]"), view(5, 0, 4, 0))
    }

    @Test fun `buffer - a view ordered only on one axis`() {
        assertProblem(notOrdered("[[0,3],[2,0]]"), view(0, 3, 2, 0))
        assertProblem(notOrdered("[[2,0],[0,3]]"), view(2, 0, 0, 3))
    }

    // --- the check is made on every resolve ---

    @Test fun `buffer - checked against the grid of its own layout`() {
        val wide = PartialLayoutType(
            name = "wide",
            cells = List(1) { List(5) { PartialKeyCellType() } },
            buffer = view(0, 4, 0, 4),
        )
        val narrow = PartialLayoutType(
            name = "narrow",
            cells = List(1) { List(2) { PartialKeyCellType() } },
            buffer = view(0, 4, 0, 4),
        )
        val result = ConfigResolver.resolve(
            PartialConfigType(globalLayoutsConfig = PartialLayoutConfigType(), layouts = listOf(wide, narrow)),
        )
        assertEquals(
            ConfigResolveResultType.Failed(
                ConfigProblemType(
                    ConfigPlaceType.Layout("narrow", null),
                    DisplayText.Resource("config_buffer_out_of_bounds", listOf(1, 2, "[[0,4],[0,4]]")),
                ),
            ),
            result,
        )
    }
}
