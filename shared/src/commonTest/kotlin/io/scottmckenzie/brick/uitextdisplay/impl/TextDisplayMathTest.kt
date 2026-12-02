package io.scottmckenzie.brick.uitextdisplay.impl

import io.scottmckenzie.brick.textfield.GridPointType
import kotlin.test.Test
import kotlin.test.assertEquals

class TextDisplayMathTest {

    private fun scroll(
        scroll: Float = 0f,
        target: Float,
        other: Float = target,
        extent: Float = 1f,
        viewport: Float = 10f,
        content: Float = 50f,
        clamp: Boolean = true,
    ) = TextDisplayMath.scrollToKeepVisible(scroll, target, other, extent, viewport, content, clamp)

    @Test
    fun `target in view leaves scroll alone`() {
        assertEquals(5f, scroll(scroll = 5f, target = 8f))
    }

    @Test
    fun `target past the end scrolls it to the end edge`() {
        assertEquals(11f, scroll(target = 20f))
    }

    @Test
    fun `target before the start scrolls it to the start edge`() {
        assertEquals(20f, scroll(scroll = 30f, target = 20f))
    }

    @Test
    fun `fractional scroll and viewport are kept`() {
        assertEquals(2.5f, scroll(scroll = 2.5f, target = 8f))
        assertEquals(10.5f, scroll(target = 20f, viewport = 10.5f))
    }

    @Test
    fun `a target with no extent can sit on the end edge`() {
        assertEquals(10f, scroll(target = 20f, extent = 0f))
    }

    @Test
    fun `scroll never passes the content end`() {
        assertEquals(40f, scroll(target = 49f))
    }

    @Test
    fun `content shorter than viewport pins scroll to zero`() {
        assertEquals(0f, scroll(scroll = 3f, target = 4f, content = 8f))
    }

    @Test
    fun `stale scroll past the content is pulled back`() {
        assertEquals(40f, scroll(scroll = 90f, target = 45f))
    }

    @Test
    fun `span that fits brings both ends into view`() {
        assertEquals(16f, scroll(target = 25f, other = 20f))
        assertEquals(16f, scroll(target = 20f, other = 25f))
    }

    @Test
    fun `span too long puts a later target at the end edge`() {
        assertEquals(21f, scroll(scroll = 5f, target = 30f, other = 0f))
    }

    @Test
    fun `span too long puts an earlier target at the start edge`() {
        assertEquals(10f, scroll(scroll = 40f, target = 10f, other = 45f))
    }

    @Test
    fun `follow ignores the fixed end column when its row is out of view`() {
        val scroll = TextDisplayMath.follow(
            scroll = GridPointType(1f, 20f),
            fixed = GridPointType(0f, 5f),
            moving = GridPointType(1f, 25f),
            viewportCols = 10f,
            viewportRows = 1f,
            gridCols = 30,
            gridRows = 2,
            clamp = true,
        )
        // counting the fixed end's column would scroll to 15
        assertEquals(GridPointType(1f, 20f), scroll)
    }

    @Test
    fun `unclamped scroll before the content is left alone`() {
        assertEquals(-4f, scroll(scroll = -4f, target = 2f, clamp = false))
    }

    @Test
    fun `unclamped scroll past the content is left alone`() {
        assertEquals(45f, scroll(scroll = 45f, target = 50f, content = 50f, clamp = false))
    }

    @Test
    fun `unclamped target out of view still scrolls just enough`() {
        assertEquals(-6f, scroll(scroll = -4f, target = -6f, clamp = false))
    }

    @Test
    fun `center puts the caret's cell in the middle`() {
        assertEquals(GridPointType(1f, 1f), TextDisplayMath.center(GridPointType(3f, 6f), 10f, 5f))
    }

    @Test
    fun `reveal moves just enough and is not held to the content`() {
        val scroll = GridPointType(-3f, -4f)
        assertEquals(scroll, TextDisplayMath.reveal(scroll, GridPointType(0f, 0f), 10f, 5f))
        assertEquals(GridPointType(-3f, 2f), TextDisplayMath.reveal(scroll, GridPointType(0f, 12f), 10f, 5f))
    }

    @Test
    fun `drag moves scroll against the finger`() {
        val scroll = TextDisplayMath.drag(GridPointType(5f, 5f), cols = 2f, rows = 1f, GridPointType(1f, 1f), 50, 50)
        assertEquals(GridPointType(4f, 3f), scroll)
    }

    @Test
    fun `drag keeps the point under the spot within the widest row and the rows`() {
        val spot = GridPointType(1f, 4f)
        assertEquals(GridPointType(-1f, -4f), TextDisplayMath.drag(GridPointType(0f, 0f), 99f, 99f, spot, 10, 3))
        assertEquals(GridPointType(1f, 6f), TextDisplayMath.drag(GridPointType(0f, 0f), -99f, -99f, spot, 10, 3))
    }

    @Test
    fun `holdTextInView keeps a cell of the grid in view`() {
        fun hold(row: Float, col: Float) =
            TextDisplayMath.holdTextInView(GridPointType(1f, 3f), GridPointType(row, col), 10f, 4f, 30, 6)
        assertEquals(GridPointType(2f, 4f), hold(2f, 4f))
        assertEquals(GridPointType(-3f, -9f), hold(-9f, -9f))
        assertEquals(GridPointType(5f, 29f), hold(99f, 99f))
    }

    @Test
    fun `holdTextInView keeps a viewport smaller than a cell over an empty grid`() {
        fun hold(row: Float, col: Float) =
            TextDisplayMath.holdTextInView(GridPointType(0f, 0f), GridPointType(row, col), 0.5f, 0.25f, 0, 1)
        assertEquals(GridPointType(0f, 0f), hold(-9f, -9f))
        assertEquals(GridPointType(0.75f, 0.5f), hold(9f, 9f))
    }

    @Test
    fun `holdTextInView does not pull in a scroll already outside`() {
        fun hold(row: Float, col: Float) =
            TextDisplayMath.holdTextInView(GridPointType(-5f, -12f), GridPointType(row, col), 10f, 4f, 30, 6)
        assertEquals(GridPointType(-5f, -12f), hold(-5f, -12f))
        assertEquals(GridPointType(-5f, -12f), hold(-6f, -13f))
        assertEquals(GridPointType(-4f, -11f), hold(-4f, -11f))
    }
}
