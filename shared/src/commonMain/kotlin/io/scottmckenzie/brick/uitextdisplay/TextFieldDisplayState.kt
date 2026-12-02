package io.scottmckenzie.brick.uitextdisplay

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.textfield.GridPointType
import io.scottmckenzie.brick.textfield.TextGrid
import io.scottmckenzie.brick.textfield.TextViewport
import io.scottmckenzie.brick.uitextdisplay.impl.DisplayDragType
import io.scottmckenzie.brick.uitextdisplay.impl.TextDisplayMath
import kotlin.math.floor

private const val MIN_ZOOM = 0.5f
private const val MAX_ZOOM = 3f

// What a text field display shows of [textField]: its zoom, its scroll, and
// where the carets are drawn. Scroll follows the field's selection, and with
// [clampToText] never shows space before the text's start or past its end.
// While a drag is in progress the text moves under a caret that stays still
// on screen, and the field is not followed; on release [onSelect] is given
// the selection with the caret where it was left. A tap gives it the selection
// with the caret where it landed. Both move the selection's active end, or its
// anchor with [movesAnchor]. This never changes the field's selection itself;
// the owner of the field does, from [onSelect]. A pan moves and zooms the text
// without touching the selection. Zoom starts at [initialZoom], and each new
// zoom is given to [onZoomChange]. The whole rows it fits are written to
// [viewport], and cleared by [onRemoved].
internal class TextFieldDisplayState(
    private val textField: TextFieldState,
    private val clampToText: Boolean = true,
    initialZoom: Float = 1f,
    private val onZoomChange: (zoom: Float) -> Unit = {},
    private val viewport: TextViewport? = null,
    private val onSelect: (anchor: Int, active: Int) -> Unit = { _, _ -> },
) {
    val grid by derivedStateOf { TextGrid(textField.text.toString()) }

    var zoom by mutableFloatStateOf(initialZoom.coerceIn(MIN_ZOOM, MAX_ZOOM))
        private set

    var scroll by mutableStateOf(GridPointType(0f, 0f))
        private set

    var movesAnchor by mutableStateOf(false)


    private var drag by mutableStateOf<DisplayDragType?>(null)

    val dragging: Boolean get() = drag != null

    var panning by mutableStateOf(false)
        private set

    private var viewportCols = 0f
    private var viewportRows = 0f

    // The zoom the viewport was last measured at.
    private var measuredZoom = zoom

    private var centerPending = false

    // What scroll was last moved for, so [follow] only moves it when the
    // text, the selection or the viewport changes.
    private var followed: Followed? = null

    private data class Followed(
        val text: String,
        val selection: TextRange,
        val movesAnchor: Boolean,
        val cols: Float,
        val rows: Float,
    )

    // The selection's offsets a drag leaves in place and moves.
    private val fixedOffset: Int get() = textField.selection.let { if (movesAnchor) it.end else it.start }
    private val movingOffset: Int get() = textField.selection.let { if (movesAnchor) it.start else it.end }

    // The end of a range a drag leaves in place.
    val fixed: GridPointType by derivedStateOf {
        val drag = drag
        when {
            drag == null -> grid.pointForOffset(fixedOffset)
            drag.fixed == null -> moving
            else -> grid.pointForOffset(drag.fixed)
        }
    }

    // The caret a drag moves.
    val moving: GridPointType by derivedStateOf {
        val drag = drag
        if (drag == null) {
            grid.pointForOffset(movingOffset)
        } else {
            grid.pullIntoText(GridPointType(scroll.row + drag.spot.row, scroll.col + drag.spot.col))
        }
    }

    val range: Boolean get() {
        val drag = drag
        return if (drag == null) !textField.selection.collapsed else drag.fixed != null
    }

    private val measured: Boolean get() = viewportCols > 0f && viewportRows > 0f

    fun onViewportSizeChanged(cols: Float, rows: Float) {
        // A size change from zooming is not followed, so the view does not
        // snap back to the caret after zooming away from it.
        if (zoom != measuredZoom) followed = followed?.copy(cols = cols, rows = rows)
        measuredZoom = zoom
        viewportCols = cols
        viewportRows = rows
        viewport?.rows = floor(rows).toInt()
        if (centerPending) center()
    }

    fun onRemoved() {
        viewport?.rows = null
    }

    // Scrolls the moving caret to the middle of the viewport. Waits for the
    // viewport to be measured; does nothing during a drag.
    fun center() {
        if (drag != null || panning) return
        if (!measured) {
            centerPending = true
            return
        }
        centerPending = false
        scroll = TextDisplayMath.center(moving, viewportCols, viewportRows)
        followed = currentFollowed()
    }

    fun follow() {
        if (drag != null || panning || !measured) return
        val key = currentFollowed()
        if (key == followed) return
        followed = key
        scroll = TextDisplayMath.follow(
            scroll = scroll,
            fixed = fixed,
            moving = moving,
            viewportCols = viewportCols,
            viewportRows = viewportRows,
            gridCols = grid.width,
            gridRows = grid.height,
            clamp = clampToText,
        )
    }

    // Scrolls just enough to bring the caret into view first.
    fun onDragStart() {
        if (drag != null || panning) return
        val collapsed = textField.selection.collapsed
        val moving = grid.pointForOffset(movingOffset)
        if (measured) scroll = TextDisplayMath.reveal(scroll, moving, viewportCols, viewportRows)
        drag = DisplayDragType(
            spot = GridPointType(moving.row - scroll.row, moving.col - scroll.col),
            fixed = if (collapsed) null else fixedOffset,
            movesAnchor = movesAnchor && !collapsed,
        )
    }

    // [cols] and [rows] are how far the finger moved, in cells.
    fun onDragMove(cols: Float, rows: Float) {
        val drag = drag ?: return
        scroll = TextDisplayMath.drag(scroll, cols, rows, drag.spot, grid.width, grid.height)
    }

    fun onPanStart() {
        if (drag != null) return
        panning = true
    }

    // [cols] and [rows] are how far the fingers moved, in cells.
    fun onPanMove(cols: Float, rows: Float) {
        if (!panning) return
        scroll = TextDisplayMath.holdTextInView(
            scroll = scroll,
            next = GridPointType(scroll.row - rows, scroll.col - cols),
            viewportCols = viewportCols,
            viewportRows = viewportRows,
            gridCols = grid.width,
            gridRows = grid.height,
        )
    }

    // Keeps [focus], a point on screen relative to scroll in cells, on the
    // same pixel.
    fun onZoom(factor: Float, focus: GridPointType) {
        if (!panning) return
        val next = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (next == zoom) return
        // How much [focus] and the viewport shrink, counted in cells.
        val shrink = zoom / next
        // Recounted now rather than on the next measure, so the pan limit
        // uses the new size straight away.
        viewportCols *= shrink
        viewportRows *= shrink
        scroll = TextDisplayMath.holdTextInView(
            scroll = scroll,
            next = GridPointType(scroll.row + focus.row * (1 - shrink), scroll.col + focus.col * (1 - shrink)),
            viewportCols = viewportCols,
            viewportRows = viewportRows,
            gridCols = grid.width,
            gridRows = grid.height,
        )
        zoom = next
        onZoomChange(next)
    }

    // After a drag the scroll stays where the drag left it, moving only if
    // the moving caret was pulled out of view. After a pan nothing changes.
    fun onRelease() {
        if (panning) {
            panning = false
            return
        }
        val drag = drag ?: return
        val offset = grid.offsetForPoint(moving)
        this.drag = null
        moveTo(offset, drag.fixed, drag.movesAnchor)
    }

    // [spot] is where the tap landed, relative to scroll, in cells. The caret
    // goes to the row under the tap, at the caret position nearest it.
    fun onTap(spot: GridPointType) {
        if (drag != null || panning) return
        val collapsed = textField.selection.collapsed
        val point = grid.pullIntoText(GridPointType(floor(scroll.row + spot.row), scroll.col + spot.col))
        moveTo(grid.offsetForPoint(point), if (collapsed) null else fixedOffset, movesAnchor && !collapsed)
    }

    // Asks [onSelect] to move the selection's moving end to [offset] and leave
    // [fixed] in place, or with no [fixed] to make one caret at [offset]. Scroll
    // moves only to bring the caret into view, which relies on [onSelect]
    // having changed the selection by the time it returns.
    private fun moveTo(offset: Int, fixed: Int?, anchorMoves: Boolean) {
        val fixed = fixed ?: offset
        val selection = if (anchorMoves) TextRange(offset, fixed) else TextRange(fixed, offset)
        if (selection != textField.selection) onSelect(selection.start, selection.end)
        if (!measured) return
        scroll = TextDisplayMath.reveal(scroll, moving, viewportCols, viewportRows)
        followed = currentFollowed()
    }

    private fun currentFollowed() = Followed(grid.text, textField.selection, movesAnchor, viewportCols, viewportRows)
}
