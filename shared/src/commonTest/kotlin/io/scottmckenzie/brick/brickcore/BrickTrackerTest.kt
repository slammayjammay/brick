package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Multitouch: each key runs its own gesture loop, so the keyboard's
 * in-progress state has to be kept per cell. These cover the
 * two-fingers-down cases that a single shared slot got wrong.
 */
class BrickTrackerTest {

    private fun binding(label: String) =
        KeybindingType(label, ImeCommandType.Insert(label), null)

    private val gesturesA = mapOf(
        emptyList<DirectionType>() to binding("a"),
        listOf(DirectionType.Up) to binding("A"),
    )
    private val gesturesB = mapOf(
        emptyList<DirectionType>() to binding("b"),
        listOf(DirectionType.Up) to binding("B"),
    )

    private fun trackerWithBothDown() = BrickTracker()
        .withPath(0, 0, emptyList(), gesturesA)
        .withPath(1, 1, emptyList(), gesturesB)

    @Test fun `nothing pressed has no overlay`() {
        assertNull(BrickTracker().overlay)
    }

    @Test fun `overlay follows the most recently pressed cell`() {
        val tracker = trackerWithBothDown()
        assertEquals(1 to 1, tracker.overlay?.let { it.row to it.col })
    }

    @Test fun `second press does not clobber the first cell's path`() {
        val tracker = BrickTracker()
            .withPath(0, 0, listOf(DirectionType.Up), gesturesA)
            .withPath(1, 1, emptyList(), gesturesB)
        assertEquals(listOf(DirectionType.Up), tracker.at(0, 0)?.path)
    }

    @Test fun `releasing the second cell restores the first cell's overlay`() {
        val tracker = trackerWithBothDown().without(1, 1)
        assertEquals(0 to 0, tracker.overlay?.let { it.row to it.col })
    }

    @Test fun `releasing the first cell leaves the second cell active`() {
        val tracker = trackerWithBothDown().without(0, 0)
        assertNull(tracker.at(0, 0))
        assertEquals(1 to 1, tracker.overlay?.let { it.row to it.col })
    }

    @Test fun `moving one cell leaves it in press order`() {
        val tracker = trackerWithBothDown()
            .withPath(0, 0, listOf(DirectionType.Up), gesturesA)
        assertEquals(1 to 1, tracker.overlay?.let { it.row to it.col })
        assertEquals(2, tracker.active.size)
    }
}
