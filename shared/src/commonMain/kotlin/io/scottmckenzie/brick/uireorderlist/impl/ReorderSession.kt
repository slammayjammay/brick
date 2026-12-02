package io.scottmckenzie.brick.uireorderlist.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt


// One round of reordering [original]: the draft order the user is arranging
// and the drag in progress, if any. Nothing here draws. The UI reports sizes
// and touch events, and reads back where each row goes. [scroll] gives how far
// the list is scrolled right now.
//
// Positions are in pixels. A drag offset is how far the dragged row has moved
// from where it started, measured along the whole list rather than the
// visible part, so scrolling during a drag is already included in it.
internal class ReorderSession<T>(
    private val original: List<T>,
    private val itemKey: (T) -> Any,
    private val scroll: () -> Int,
) {
    // Where a drag began, and how far the pointer has gone since. Both, plus
    // the scroll, are enough to work out the dragged row's position at any
    // moment.
    private data class Drag(
        val startIndex: Int,
        val pointerDelta: Float,
        val scrollAtStart: Int,
    )

    // The items in the order the user has arranged them so far.
    var items: List<T> by mutableStateOf(original)
        private set

    // Set by the UI. Zero until the rows have been measured.
    var rowHeight by mutableFloatStateOf(0f)

    // Height of the visible part of the list. Set by the UI.
    var viewportHeight by mutableFloatStateOf(0f)

    private var drag by mutableStateOf<Drag?>(null)

    val isDragging: Boolean get() = drag != null

    // Whether [items] is in a different order than it started.
    val hasChanged: Boolean get() = items.map(itemKey) != original.map(itemKey)

    fun isDragged(index: Int): Boolean = drag?.startIndex == index

    // How far the dragged row is from its own slot. Zero when nothing is
    // dragged.
    fun dragOffset(): Float = drag?.let { offsetOf(it) } ?: 0f

    // How many slots the row at [index] sits away from its own while another
    // row is dragged: -1 up, 1 down, 0 stays. Rows between the dragged row's
    // start and its target move one slot to fill the gap.
    fun shiftSteps(index: Int): Int {
        val current = drag ?: return 0
        val target = targetOf(current)
        return when {
            index in (current.startIndex + 1)..target -> -1
            index in target until current.startIndex -> 1
            else -> 0
        }
    }

    // Starts dragging the row at [index]. Ignored while a drag is running.
    fun startDrag(index: Int) {
        require(index in items.indices) { "unknown position: $index" }
        if (drag == null) drag = Drag(index, 0f, scroll())
    }

    // The next three only act when the running drag is the row at [index].

    fun dragBy(index: Int, dy: Float) {
        val current = drag?.takeIf { it.startIndex == index } ?: return
        drag = current.copy(pointerDelta = current.pointerDelta + dy)
    }

    // Drops the dragged row in the slot it is over.
    fun endDrag(index: Int) {
        val current = drag?.takeIf { it.startIndex == index } ?: return
        items = items.toMutableList().also { it.add(targetOf(current), it.removeAt(current.startIndex)) }
        drag = null
    }

    fun cancelDrag(index: Int) {
        if (drag?.startIndex == index) drag = null
    }

    // How far to scroll this frame while a row is dragged. Within [edgeZone]
    // of the visible area's top or bottom it scrolls toward that side, faster
    // the closer to the edge, up to [maxStep]. Negative is up. Zero when
    // nothing is dragged.
    fun edgeScrollDelta(edgeZone: Float, maxStep: Float): Float {
        val current = drag ?: return 0f
        if (edgeZone <= 0f) return 0f
        val top = current.startIndex * rowHeight + offsetOf(current) - scroll()
        val bottom = top + rowHeight
        val topDepth = (edgeZone - top).coerceIn(0f, edgeZone)
        val bottomDepth = (bottom - (viewportHeight - edgeZone)).coerceIn(0f, edgeZone)
        if (topDepth > 0f && bottomDepth > 0f) return 0f
        return (bottomDepth - topDepth) / edgeZone * maxStep
    }

    // Kept inside the list: no higher than the first slot, no lower than the
    // last.
    private fun offsetOf(drag: Drag): Float = (drag.pointerDelta + (scroll() - drag.scrollAtStart))
        .coerceIn(-drag.startIndex * rowHeight, (items.size - 1 - drag.startIndex) * rowHeight)

    // The slot the dragged row would land in if let go now. It changes when
    // the row's middle passes the gap between slots.
    private fun targetOf(drag: Drag): Int {
        if (rowHeight <= 0f) return drag.startIndex
        return (drag.startIndex + offsetOf(drag) / rowHeight).roundToInt().coerceIn(0, items.size - 1)
    }
}
