package io.scottmckenzie.brick.uitextdisplay

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.textfield.GridPointType
import io.scottmckenzie.brick.textfield.TextViewport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Viewport is 10 columns by 3 rows. [follow] runs after each change, as each
// drawn frame would.
class TextFieldDisplayStateTest {

    private fun displayed(
        text: String,
        selection: TextRange = TextRange(0),
        clampToText: Boolean = true,
    ): Pair<TextFieldDisplayState, TextFieldState> {
        val field = TextFieldState(text, selection)
        val view = TextFieldDisplayState(field, clampToText) { anchor, active ->
            field.edit { this.selection = TextRange(anchor, active) }
        }
        view.onViewportSizeChanged(cols = 10f, rows = 3f)
        view.follow()
        return view to field
    }

    // A display whose [onSelect] only records what it was given, leaving the
    // field as it is.
    private fun recording(
        text: String,
        selection: TextRange = TextRange(0),
    ): Triple<TextFieldDisplayState, TextFieldState, List<Pair<Int, Int>>> {
        val field = TextFieldState(text, selection)
        val calls = mutableListOf<Pair<Int, Int>>()
        val view = TextFieldDisplayState(field) { anchor, active -> calls += anchor to active }
        view.onViewportSizeChanged(cols = 10f, rows = 3f)
        view.follow()
        return Triple(view, field, calls)
    }

    private fun TextFieldDisplayState.drag(cols: Float, rows: Float = 0f) {
        onDragStart()
        onDragMove(cols, rows)
        onRelease()
    }

    @Test
    fun `caret moving off the right scrolls it onto the edge`() {
        val (view, field) = displayed("a".repeat(50))
        field.edit { selection = TextRange(30) }
        view.follow()
        assertEquals(20f, view.scroll.col)
    }

    @Test
    fun `caret moving back left scrolls just enough`() {
        val (view, field) = displayed("a".repeat(50), TextRange(30))
        field.edit { selection = TextRange(15) }
        view.follow()
        assertEquals(15f, view.scroll.col)
    }

    @Test
    fun `caret moving down a row scrolls vertically`() {
        val (view, field) = displayed("a\nb\nc\nd\ne")
        field.edit { selection = TextRange(8) }
        view.follow()
        assertEquals(2f, view.scroll.row)
    }

    @Test
    fun `caret after the last character of a full row needs no scroll`() {
        val (view, _) = displayed("abcdefghij", TextRange(10))
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `shrinking text pulls a stale scroll back`() {
        val (view, field) = displayed("a".repeat(50), TextRange(50))
        field.edit { replace(0, length, "abc"); selection = TextRange(3) }
        view.follow()
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `nothing scrolls before the viewport is measured`() {
        val view = TextFieldDisplayState(TextFieldState("a".repeat(50), TextRange(30)))
        view.follow()
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `range that fits scrolls both carets into view`() {
        val (view, field) = displayed("a".repeat(50))
        field.edit { selection = TextRange(20, 25) }
        view.follow()
        assertEquals(15f, view.scroll.col)
    }

    @Test
    fun `follow does not move scroll again when nothing changed`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.drag(cols = 2f)
        val left = view.scroll
        view.follow()
        assertEquals(left, view.scroll)
    }

    @Test
    fun `dragging moves the text under a caret that stays on screen`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onDragMove(cols = -2.5f, rows = 0f)
        assertEquals(GridPointType(0f, 2.5f), view.scroll)
        assertEquals(GridPointType(0f, 7.5f), view.moving)
        assertEquals(GridPointType(0f, 7.5f), view.fixed)
    }

    @Test
    fun `the field does not change until release`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onDragMove(cols = -2.4f, rows = 0f)
        assertEquals(TextRange(5), field.selection)
        view.onRelease()
        assertEquals(TextRange(7), field.selection)
        assertEquals(GridPointType(0f, 7f), view.moving)
    }

    @Test
    fun `scroll stays where the drag left it`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.drag(cols = -2.4f)
        assertEquals(GridPointType(0f, 2.4f), view.scroll)
    }

    @Test
    fun `dragging a range moves only the active end`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 5))
        view.onDragStart()
        view.onDragMove(cols = -3f, rows = 0f)
        assertTrue(view.range)
        assertEquals(GridPointType(0f, 2f), view.fixed)
        assertEquals(GridPointType(0f, 8f), view.moving)
        view.onRelease()
        assertEquals(TextRange(2, 8), field.selection)
    }

    @Test
    fun `with movesAnchor the anchor is the moving end`() {
        val (view, _) = displayed("a".repeat(50), TextRange(2, 5))
        view.movesAnchor = true
        assertEquals(GridPointType(0f, 2f), view.moving)
        assertEquals(GridPointType(0f, 5f), view.fixed)
    }

    @Test
    fun `with movesAnchor a drag moves only the anchor`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 5))
        view.movesAnchor = true
        view.onDragStart()
        view.onDragMove(cols = 1f, rows = 0f)
        assertTrue(view.range)
        assertEquals(GridPointType(0f, 5f), view.fixed)
        assertEquals(GridPointType(0f, 1f), view.moving)
        view.onRelease()
        assertEquals(TextRange(1, 5), field.selection)
    }

    @Test
    fun `an anchor dragged past the active end stays the anchor`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 5))
        view.movesAnchor = true
        view.drag(cols = -5f)
        assertEquals(TextRange(7, 5), field.selection)
    }

    @Test
    fun `with movesAnchor a drag with one caret moves the caret`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.movesAnchor = true
        view.drag(cols = -2f)
        assertEquals(TextRange(7), field.selection)
    }

    @Test
    fun `switching movesAnchor scrolls just enough to show the moving end`() {
        val (view, _) = displayed("a".repeat(50), TextRange(2, 30))
        assertEquals(20f, view.scroll.col)
        view.movesAnchor = true
        view.follow()
        assertEquals(2f, view.scroll.col)
    }

    @Test
    fun `a drag with one caret stays one caret`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onDragMove(cols = -3f, rows = 0f)
        assertFalse(view.range)
    }

    @Test
    fun `the caret is pulled to the end of a shorter line`() {
        val (view, field) = displayed("abcdef\nab", TextRange(6))
        view.onDragStart()
        view.onDragMove(cols = 0f, rows = -1f)
        assertEquals(GridPointType(1f, 2f), view.moving)
        view.onRelease()
        assertEquals(TextRange(9), field.selection)
    }

    @Test
    fun `changes to the field are not followed during a drag`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        field.edit { selection = TextRange(40) }
        view.follow()
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `a tap changes nothing`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.drag(cols = 0f)
        assertEquals(TextRange(5), field.selection)
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `a drag starting with the caret out of view scrolls it just into view`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5), clampToText = false)
        view.onPanStart()
        view.onPanMove(cols = -20f, rows = 0f)
        view.onRelease()
        view.onDragStart()
        assertEquals(GridPointType(0f, 5f), view.scroll)
        view.onDragMove(cols = -2f, rows = 0f)
        view.onRelease()
        assertEquals(TextRange(7), field.selection)
    }

    @Test
    fun `panning moves the text without moving the selection`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5), clampToText = false)
        view.onPanStart()
        view.onPanMove(cols = -12f, rows = 0f)
        assertEquals(GridPointType(0f, 12f), view.scroll)
        assertEquals(GridPointType(0f, 5f), view.moving)
        view.onRelease()
        view.follow()
        assertEquals(TextRange(5), field.selection)
        assertEquals(GridPointType(0f, 12f), view.scroll)
    }

    @Test
    fun `panning keeps a cell of the text in view`() {
        val (view, _) = displayed("a".repeat(20) + "\nb", clampToText = false)
        view.onPanStart()
        view.onPanMove(cols = 99f, rows = 99f)
        assertEquals(GridPointType(-2f, -9f), view.scroll)
        view.onPanMove(cols = -999f, rows = -999f)
        assertEquals(GridPointType(1f, 19f), view.scroll)
    }

    @Test
    fun `a drag does not start during a pan`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.onPanStart()
        view.onDragStart()
        assertFalse(view.dragging)
    }

    @Test
    fun `a pan does not start during a drag`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onPanStart()
        assertFalse(view.panning)
    }

    @Test
    fun `changes to the field during a pan are followed after release`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.onPanStart()
        field.edit { selection = TextRange(40) }
        view.follow()
        assertEquals(GridPointType(0f, 0f), view.scroll)
        view.onRelease()
        view.follow()
        assertEquals(30f, view.scroll.col)
    }

    @Test
    fun `zooming keeps the point between the fingers on the same pixel`() {
        val (view, _) = displayed("a".repeat(50), TextRange(8))
        view.onPanStart()
        // The fingers are 8 cells in; at twice the zoom that spot is 4 cells
        // in, so scroll moves 4 cells right.
        view.onZoom(2f, GridPointType(0f, 8f))
        assertEquals(2f, view.zoom)
        assertEquals(GridPointType(0f, 4f), view.scroll)
        assertEquals(GridPointType(0f, 8f), view.moving)
    }

    @Test
    fun `zooming needs a pan`() {
        val (view, _) = displayed("abc")
        view.onDragStart()
        view.onZoom(2f, GridPointType(0f, 0f))
        assertEquals(1f, view.zoom)
    }

    @Test
    fun `zoom is held between its limits`() {
        val (view, _) = displayed("abc")
        view.onPanStart()
        view.onZoom(100f, GridPointType(0f, 0f))
        assertEquals(3f, view.zoom)
    }

    @Test
    fun `zoom starts at the given zoom, held between its limits`() {
        assertEquals(2f, TextFieldDisplayState(TextFieldState("abc"), initialZoom = 2f).zoom)
        assertEquals(3f, TextFieldDisplayState(TextFieldState("abc"), initialZoom = 100f).zoom)
    }

    @Test
    fun `the whole rows that fit are written to the viewport, until removed`() {
        val viewport = TextViewport()
        val view = TextFieldDisplayState(TextFieldState("abc"), viewport = viewport)
        assertNull(viewport.rows)
        view.onViewportSizeChanged(cols = 10f, rows = 5.7f)
        assertEquals(5, viewport.rows)
        view.onViewportSizeChanged(cols = 10f, rows = 8f)
        assertEquals(8, viewport.rows)
        view.onRemoved()
        assertNull(viewport.rows)
    }

    @Test
    fun `each new zoom is reported`() {
        val zooms = mutableListOf<Float>()
        val view = TextFieldDisplayState(TextFieldState("abc"), onZoomChange = { zooms += it })
        view.onViewportSizeChanged(cols = 10f, rows = 3f)
        view.onPanStart()
        view.onZoom(2f, GridPointType(0f, 0f))
        view.onZoom(100f, GridPointType(0f, 0f))
        view.onZoom(2f, GridPointType(0f, 0f))
        assertEquals(listOf(2f, 3f), zooms)
    }

    @Test
    fun `the view does not snap back to the caret after zooming`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5), clampToText = false)
        view.onPanStart()
        view.onPanMove(cols = -20f, rows = 0f)
        view.onZoom(2f, GridPointType(0f, 0f))
        view.onRelease()
        val left = view.scroll
        view.onViewportSizeChanged(cols = 5f, rows = 1.5f)
        view.follow()
        assertEquals(left, view.scroll)
    }

    @Test
    fun `a resize without zooming is still followed`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        field.edit { selection = TextRange(9) }
        view.follow()
        view.onViewportSizeChanged(cols = 5f, rows = 3f)
        view.follow()
        assertEquals(4f, view.scroll.col)
    }

    @Test
    fun `center puts the caret in the middle of the viewport`() {
        val (view, _) = displayed("a".repeat(50), TextRange(2), clampToText = false)
        view.center()
        assertEquals(GridPointType(-1f, -3f), view.scroll)
    }

    @Test
    fun `center waits for the viewport to be measured`() {
        val view = TextFieldDisplayState(TextFieldState("a".repeat(50), TextRange(2)), clampToText = false)
        view.center()
        assertEquals(GridPointType(0f, 0f), view.scroll)
        view.onViewportSizeChanged(cols = 10f, rows = 3f)
        assertEquals(GridPointType(-1f, -3f), view.scroll)
    }

    @Test
    fun `center after a drag puts the new caret in the middle`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5), clampToText = false)
        view.drag(cols = -10f)
        view.center()
        assertEquals(TextRange(15), field.selection)
        assertEquals(GridPointType(-1f, 10f), view.scroll)
    }

    @Test
    fun `center does nothing during a drag`() {
        val (view, _) = displayed("a".repeat(50), TextRange(5), clampToText = false)
        view.onDragStart()
        view.center()
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `follow keeps space before the text when not clamped`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2), clampToText = false)
        view.center()
        field.edit { replace(2, 2, "b"); selection = TextRange(3) }
        view.follow()
        assertEquals(GridPointType(-1f, -3f), view.scroll)
    }

    @Test
    fun `follow pulls space before the text back when clamped`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2))
        view.center()
        field.edit { replace(2, 2, "b"); selection = TextRange(3) }
        view.follow()
        assertEquals(GridPointType(0f, 0f), view.scroll)
    }

    @Test
    fun `a tap moves one caret to the tapped spot`() {
        val (view, field) = displayed("a".repeat(50))
        view.onTap(GridPointType(0.5f, 3.4f))
        assertEquals(TextRange(3), field.selection)
    }

    @Test
    fun `a tap goes to the nearer side of a grapheme`() {
        val (view, field) = displayed("a".repeat(50))
        view.onTap(GridPointType(0.5f, 3.6f))
        assertEquals(TextRange(4), field.selection)
    }

    @Test
    fun `a tap low in a row stays on that row`() {
        val (view, field) = displayed("abc\ndef\nghi")
        view.onTap(GridPointType(0.9f, 1f))
        assertEquals(TextRange(1), field.selection)
    }

    @Test
    fun `a tap past a row's end goes to the row's end`() {
        val (view, field) = displayed("abcdef\nab")
        view.onTap(GridPointType(1.5f, 7f))
        assertEquals(TextRange(9), field.selection)
    }

    @Test
    fun `a tap below the last row goes to the last row`() {
        val (view, field) = displayed("ab\ncd")
        view.onTap(GridPointType(2.5f, 1f))
        assertEquals(TextRange(4), field.selection)
    }

    @Test
    fun `a tap counts from the scroll`() {
        val (view, field) = displayed("a".repeat(50), TextRange(30))
        view.onTap(GridPointType(0.5f, 3f))
        assertEquals(TextRange(23), field.selection)
    }

    @Test
    fun `a tap moves only the active end of a range`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 5))
        view.onTap(GridPointType(0.5f, 8f))
        assertEquals(TextRange(2, 8), field.selection)
    }

    @Test
    fun `with movesAnchor a tap moves only the anchor`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 5))
        view.movesAnchor = true
        view.onTap(GridPointType(0.5f, 8f))
        assertEquals(TextRange(8, 5), field.selection)
    }

    @Test
    fun `with movesAnchor a tap with one caret moves the caret`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.movesAnchor = true
        view.onTap(GridPointType(0.5f, 2f))
        assertEquals(TextRange(2), field.selection)
    }

    @Test
    fun `after a tap the view does not scroll to the fixed end`() {
        val (view, field) = displayed("a".repeat(50), TextRange(2, 30))
        assertEquals(20f, view.scroll.col)
        view.onTap(GridPointType(0.5f, 5f))
        view.follow()
        assertEquals(TextRange(2, 25), field.selection)
        assertEquals(20f, view.scroll.col)
    }

    @Test
    fun `a tap scrolls to a caret pulled out of view`() {
        val (view, field) = displayed("ab\n" + "a".repeat(50), TextRange(53), clampToText = false)
        assertEquals(40f, view.scroll.col)
        view.onTap(GridPointType(0.5f, 5f))
        assertEquals(TextRange(2), field.selection)
        assertEquals(2f, view.scroll.col)
    }

    @Test
    fun `a tap does nothing during a drag`() {
        val (view, field) = displayed("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onTap(GridPointType(0.5f, 2f))
        assertEquals(TextRange(5), field.selection)
    }

    @Test
    fun `a tap gives onSelect the new selection and leaves the field alone`() {
        val (view, field, calls) = recording("a".repeat(50))
        view.onTap(GridPointType(0.5f, 3.4f))
        assertEquals(listOf(3 to 3), calls)
        assertEquals(TextRange(0), field.selection)
    }

    @Test
    fun `a tap with a range gives onSelect the range with the active end moved`() {
        val (view, _, calls) = recording("a".repeat(50), TextRange(2, 5))
        view.onTap(GridPointType(0.5f, 8f))
        assertEquals(listOf(2 to 8), calls)
    }

    @Test
    fun `with movesAnchor a tap gives onSelect the range with the anchor moved`() {
        val (view, _, calls) = recording("a".repeat(50), TextRange(2, 5))
        view.movesAnchor = true
        view.onTap(GridPointType(0.5f, 8f))
        assertEquals(listOf(8 to 5), calls)
    }

    @Test
    fun `a tap that leaves the selection as it is does not call onSelect`() {
        val (view, _, calls) = recording("a".repeat(50), TextRange(3))
        view.onTap(GridPointType(0.5f, 3.4f))
        assertEquals(emptyList(), calls)
    }

    @Test
    fun `a drag calls onSelect once, on release`() {
        val (view, field, calls) = recording("a".repeat(50), TextRange(5))
        view.onDragStart()
        view.onDragMove(cols = -2.4f, rows = 0f)
        assertEquals(emptyList(), calls)
        view.onRelease()
        assertEquals(listOf(7 to 7), calls)
        assertEquals(TextRange(5), field.selection)
    }

    @Test
    fun `a pan does not call onSelect`() {
        val (view, _, calls) = recording("a".repeat(50), TextRange(5))
        view.onPanStart()
        view.onPanMove(cols = -12f, rows = 0f)
        view.onRelease()
        assertEquals(emptyList(), calls)
    }
}
