package io.scottmckenzie.brick.textfield

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextGridTest {

    @Test
    fun `empty text is one empty row`() {
        val grid = TextGrid("")
        assertEquals(1, grid.height)
        assertEquals(0, grid.rowWidth(0))
    }

    @Test
    fun `line feeds split rows`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(2, grid.height)
        assertEquals(GridCellType(1, 0), grid.cellForOffset(3))
        assertEquals(3, grid.offsetForCell(GridCellType(1, 0)))
    }

    @Test
    fun `carriage return before a line feed is part of the break`() {
        val grid = TextGrid("ab\r\ncd")
        assertEquals(2, grid.rowWidth(0))
        assertEquals(2, grid.offsetForCell(GridCellType(0, 9)))
        assertEquals(4, grid.offsetForCell(GridCellType(1, 0)))
    }

    @Test
    fun `emoji takes one cell`() {
        val grid = TextGrid("a😀b")
        assertEquals(3, grid.rowWidth(0))
        assertEquals(3, grid.offsetForCell(GridCellType(0, 2)))
        assertEquals("😀", grid.cellText(0, 1))
    }

    @Test
    fun `combining mark shares its letter's cell`() {
        val grid = TextGrid("e\u0301x")
        assertEquals(2, grid.rowWidth(0))
        assertEquals(2, grid.offsetForCell(GridCellType(0, 1)))
    }

    @Test
    fun `joiner before a line feed does not swallow the break`() {
        val grid = TextGrid("a\u200D\nb")
        assertEquals(2, grid.height)
        assertEquals(1, grid.rowWidth(0))
        assertEquals(2, grid.offsetForCell(GridCellType(0, 1)))
        assertEquals(3, grid.offsetForCell(GridCellType(1, 0)))
    }

    @Test
    fun `width is the longest row`() {
        assertEquals(5, TextGrid("ab\nhello\n").width)
    }

    @Test
    fun `offsets map to cells`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(GridCellType(0, 0), grid.cellForOffset(0))
        assertEquals(GridCellType(0, 2), grid.cellForOffset(2))
        assertEquals(GridCellType(1, 0), grid.cellForOffset(3))
        assertEquals(GridCellType(1, 2), grid.cellForOffset(5))
    }

    @Test
    fun `offset inside a grapheme counts as just past it`() {
        assertEquals(GridCellType(0, 1), TextGrid("😀").cellForOffset(1))
    }

    @Test
    fun `cells map back to offsets`() {
        val grid = TextGrid("a😀\ncd")
        assertEquals(0, grid.offsetForCell(GridCellType(0, 0)))
        assertEquals(3, grid.offsetForCell(GridCellType(0, 2)))
        assertEquals(5, grid.offsetForCell(GridCellType(1, 1)))
    }

    @Test
    fun `a cell outside the grid is pulled in`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(2, grid.offsetForCell(GridCellType(0, 9)))
        assertEquals(5, grid.offsetForCell(GridCellType(9, 9)))
        assertEquals(0, grid.offsetForCell(GridCellType(-1, -1)))
    }

    @Test
    fun `offsets map to points`() {
        assertEquals(GridPointType(1f, 2f), TextGrid("ab\ncd").pointForOffset(5))
    }

    @Test
    fun `points snap to the nearest caret`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(1, grid.offsetForPoint(GridPointType(0.4f, 0.6f)))
        assertEquals(4, grid.offsetForPoint(GridPointType(0.6f, 1.4f)))
    }

    @Test
    fun `a point past a row's end snaps to the row's end`() {
        assertEquals(2, TextGrid("ab\ncdef").offsetForPoint(GridPointType(0f, 3.7f)))
    }

    @Test
    fun `a point is pulled to the end of the row it is nearest`() {
        val grid = TextGrid("ab\ncdef")
        assertEquals(GridPointType(0.4f, 2f), grid.pullIntoText(GridPointType(0.4f, 3.5f)))
        assertEquals(GridPointType(0.6f, 3.5f), grid.pullIntoText(GridPointType(0.6f, 3.5f)))
    }

    @Test
    fun `a point is pulled between the first and last row`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(GridPointType(0f, 0f), grid.pullIntoText(GridPointType(-2f, -1f)))
        assertEquals(GridPointType(1f, 2f), grid.pullIntoText(GridPointType(5f, 9f)))
    }

    @Test
    fun `selection spans fill middle rows and skip empty ones`() {
        val grid = TextGrid("hello\n\nworld!")
        val start = GridPointType(0f, 2f)
        val end = GridPointType(2f, 3f)
        val expected = listOf(GridSpanType(0, 2f, 5f), GridSpanType(2, 0f, 3f))
        assertEquals(expected, grid.selectionSpans(start, end))
        assertEquals(expected, grid.selectionSpans(end, start))
    }

    @Test
    fun `selection spans end at fractional columns`() {
        val grid = TextGrid("hello")
        assertEquals(listOf(GridSpanType(0, 1f, 2.5f)), grid.selectionSpans(GridPointType(0f, 2.5f), GridPointType(0f, 1f)))
    }

    @Test
    fun `selection span ends count as on their nearest row`() {
        val grid = TextGrid("ab\ncd")
        assertEquals(
            listOf(GridSpanType(0, 1f, 2f), GridSpanType(1, 0f, 1.5f)),
            grid.selectionSpans(GridPointType(0f, 1f), GridPointType(0.6f, 1.5f)),
        )
    }

    @Test
    fun `selection spans only cover the rows asked for`() {
        val grid = TextGrid("ab\ncd\nef")
        val spans = grid.selectionSpans(GridPointType(0f, 0f), GridPointType(2f, 2f), within = 1..1)
        assertEquals(listOf(GridSpanType(1, 0f, 2f)), spans)
    }

    @Test
    fun `collapsed selection has no spans`() {
        val at = GridPointType(0f, 2f)
        assertTrue(TextGrid("hello").selectionSpans(at, at).isEmpty())
    }
}
