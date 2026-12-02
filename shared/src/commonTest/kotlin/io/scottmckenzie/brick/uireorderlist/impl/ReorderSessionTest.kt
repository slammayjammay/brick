package io.scottmckenzie.brick.uireorderlist.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReorderSessionTest {

    private var scroll = 0

    private fun session(count: Int = 4, rowHeight: Float = 40f, viewportHeight: Float = 400f) =
        ReorderSession(List(count) { ('a' + it).toString() }, { it }) { scroll }.also {
            it.rowHeight = rowHeight
            it.viewportHeight = viewportHeight
        }

    private fun ReorderSession<String>.drag(startIndex: Int, by: Float) {
        startDrag(startIndex)
        dragBy(startIndex, by)
    }

    // Drops the row at [startIndex] after dragging it by [by], and returns the
    // resulting order.
    private fun order(startIndex: Int, by: Float, count: Int = 4, rowHeight: Float = 40f): List<String> {
        val s = session(count, rowHeight)
        s.drag(startIndex, by)
        s.endDrag(startIndex)
        return s.items
    }

    @Test
    fun `starts in the original order with nothing dragged`() {
        val s = session()
        assertEquals(listOf("a", "b", "c", "d"), s.items)
        assertFalse(s.isDragging)
        assertFalse(s.hasChanged)
        assertEquals(0f, s.dragOffset())
        assertEquals(0, s.shiftSteps(1))
    }

    @Test
    fun `dragged row follows the pointer`() {
        val s = session()
        s.drag(1, 30f)
        assertEquals(30f, s.dragOffset())
        s.dragBy(1, -60f)
        assertEquals(-30f, s.dragOffset())
    }

    @Test
    fun `dragged row stops at the first slot`() {
        val s = session()
        s.drag(1, -500f)
        assertEquals(-40f, s.dragOffset())
    }

    @Test
    fun `dragged row stops at the last slot`() {
        val s = session()
        s.drag(1, 500f)
        assertEquals(80f, s.dragOffset())
    }

    @Test
    fun `scrolling during a drag moves the dragged row`() {
        scroll = 100
        val s = session()
        s.drag(1, 10f)
        scroll = 125
        assertEquals(35f, s.dragOffset())
    }

    @Test
    fun `row stays put for a small drag`() {
        assertEquals(listOf("a", "b", "c", "d"), order(1, 15f))
        assertEquals(listOf("a", "b", "c", "d"), order(1, -15f))
    }

    @Test
    fun `row moves once it passes the gap between slots`() {
        assertEquals(listOf("a", "c", "b", "d"), order(1, 25f))
        assertEquals(listOf("b", "a", "c", "d"), order(1, -25f))
    }

    @Test
    fun `row can skip several slots`() {
        assertEquals(listOf("b", "c", "d", "a"), order(0, 110f))
        assertEquals(listOf("d", "a", "b", "c"), order(3, -110f))
    }

    @Test
    fun `row never leaves the list`() {
        assertEquals(listOf("a", "b", "d", "c"), order(2, 900f))
        assertEquals(listOf("c", "a", "b", "d"), order(2, -900f))
    }

    @Test
    fun `row stays at the start before any row height is known`() {
        assertEquals(listOf("a", "b", "c", "d"), order(2, 900f, rowHeight = 0f))
    }

    @Test
    fun `ending a drag keeps the new order and clears the drag`() {
        val s = session()
        s.drag(0, 80f)
        s.endDrag(0)
        assertEquals(listOf("b", "c", "a", "d"), s.items)
        assertFalse(s.isDragging)
        assertEquals(0f, s.dragOffset())
        assertEquals(0, s.shiftSteps(1))
    }

    @Test
    fun `cancelling a drag keeps the order and clears the drag`() {
        val s = session()
        s.drag(0, 80f)
        s.cancelDrag(0)
        assertEquals(listOf("a", "b", "c", "d"), s.items)
        assertFalse(s.isDragging)
    }

    @Test
    fun `a second drag does not start while one is running`() {
        val s = session()
        s.drag(1, 10f)
        s.startDrag(2)
        assertTrue(s.isDragged(1))
        assertFalse(s.isDragged(2))
        assertEquals(10f, s.dragOffset())
    }

    @Test
    fun `events from a row that is not being dragged are ignored`() {
        val s = session()
        s.drag(1, 80f)
        s.dragBy(2, 40f)
        assertEquals(80f, s.dragOffset())
        s.cancelDrag(2)
        assertTrue(s.isDragging)
        s.endDrag(2)
        assertTrue(s.isDragging)
        assertEquals(listOf("a", "b", "c", "d"), s.items)
    }

    @Test
    fun `drag rejects a position that does not exist`() {
        val s = session()
        assertFailsWith<IllegalArgumentException> { s.startDrag(4) }
        assertFailsWith<IllegalArgumentException> { s.startDrag(-1) }
    }

    @Test
    fun `order is changed only when the rows end up in a different order`() {
        val s = session()
        s.drag(0, 40f)
        s.endDrag(0)
        assertTrue(s.hasChanged)
        s.drag(0, 40f)
        s.endDrag(0)
        assertFalse(s.hasChanged)
    }

    @Test
    fun `dragging down shifts the rows it passes up`() {
        val s = session(count = 5)
        s.drag(1, 80f) // over slot 3
        assertEquals(0, s.shiftSteps(0))
        assertEquals(0, s.shiftSteps(1))
        assertEquals(-1, s.shiftSteps(2))
        assertEquals(-1, s.shiftSteps(3))
        assertEquals(0, s.shiftSteps(4))
    }

    @Test
    fun `dragging up shifts the rows it passes down`() {
        val s = session(count = 5)
        s.drag(3, -80f) // over slot 1
        assertEquals(0, s.shiftSteps(0))
        assertEquals(1, s.shiftSteps(1))
        assertEquals(1, s.shiftSteps(2))
        assertEquals(0, s.shiftSteps(3))
        assertEquals(0, s.shiftSteps(4))
    }

    @Test
    fun `no row shifts while the dragged row is over its own slot`() {
        val s = session(count = 5)
        s.drag(2, 10f)
        for (index in 0..4) assertEquals(0, s.shiftSteps(index))
    }

    private fun edgeDelta(s: ReorderSession<String>) = s.edgeScrollDelta(edgeZone = 50f, maxStep = 20f)

    @Test
    fun `no scroll when nothing is dragged`() {
        assertEquals(0f, edgeDelta(session(count = 10)))
    }

    @Test
    fun `no scroll while the row is away from both edges`() {
        val s = session(count = 10)
        s.drag(2, 20f) // top 100, bottom 140
        assertEquals(0f, edgeDelta(s))
    }

    @Test
    fun `scroll up when the row nears the top`() {
        val s = session(count = 10)
        s.drag(1, -15f) // top 25, bottom 65
        assertEquals(-10f, edgeDelta(s))
    }

    @Test
    fun `scroll down when the row nears the bottom`() {
        val s = session(count = 10, rowHeight = 50f)
        s.drag(6, 25f) // top 325, bottom 375
        assertEquals(10f, edgeDelta(s))
    }

    @Test
    fun `scroll is fastest once the row is at or past the edge`() {
        scroll = 70
        val above = session(count = 10)
        above.drag(1, 0f) // top -30, bottom 10
        assertEquals(-20f, edgeDelta(above))

        scroll = 0
        val below = session(count = 10, rowHeight = 70f)
        below.drag(5, 30f) // top 380, bottom 450
        assertEquals(20f, edgeDelta(below))
    }

    @Test
    fun `no scroll when the row touches both edge zones`() {
        val s = session(count = 10, rowHeight = 380f)
        s.drag(0, 10f) // top 10, bottom 390
        assertEquals(0f, edgeDelta(s))
    }

    @Test
    fun `no scroll without an edge zone`() {
        scroll = 70
        val s = session(count = 10)
        s.drag(1, 0f)
        assertEquals(0f, s.edgeScrollDelta(edgeZone = 0f, maxStep = 20f))
    }
}
