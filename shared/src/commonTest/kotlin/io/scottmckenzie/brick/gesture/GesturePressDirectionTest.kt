package io.scottmckenzie.brick.gesture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GesturePressDirectionTest {

    private fun direction(dx: Float, dy: Float, threshold: Float = 20f): DirectionType? {
        val press = GesturePress(threshold, holdDelayMs = 400L, GestureSetType(emptySet<GestureType>()))
        press.onDown(0f, 0f, 0L)
        val moved = press.onMove(dx, dy, 1L) as GestureEventType.PathChanged? ?: return null
        return moved.path.single()
    }

    @Test fun `null when displacement is zero`() =
        assertNull(direction(0f, 0f))

    @Test fun `null when displacement is below threshold`() =
        assertNull(direction(5f, 5f))

    @Test fun `exactly below threshold is null`() =
        // 19^2 + 0^2 = 361 < 400 = 20^2
        assertNull(direction(19f, 0f))

    @Test fun `just above threshold is directional`() =
        // 21^2 + 0^2 = 441 > 400 = 20^2
        assertEquals(DirectionType.Right, direction(21f, 0f))

    @Test fun `up when dy negative and dominant`() =
        assertEquals(DirectionType.Up, direction(5f, -30f))

    @Test fun `down when dy positive and dominant`() =
        assertEquals(DirectionType.Down, direction(5f, 30f))

    @Test fun `left when dx negative and dominant`() =
        assertEquals(DirectionType.Left, direction(-30f, 5f))

    @Test fun `right when dx positive and dominant`() =
        assertEquals(DirectionType.Right, direction(30f, 5f))

    @Test fun `diagonal favours larger axis`() =
        assertEquals(DirectionType.Up, direction(20f, -40f))

    // --- degenerate thresholds ---
    // A misconfigured gesture_threshold of 0 (or less) must not turn every
    // stray pixel, or no movement at all, into a direction.

    @Test fun `zero movement is null even at zero threshold`() =
        assertNull(direction(0f, 0f, threshold = 0f))

    @Test fun `sub-pixel movement is null at zero threshold`() =
        assertNull(direction(0.5f, 0f, threshold = 0f))

    @Test fun `zero movement is null at negative threshold`() =
        assertNull(direction(0f, 0f, threshold = -20f))

    @Test fun `real movement still classifies at zero threshold`() =
        assertEquals(DirectionType.Right, direction(5f, 0f, threshold = 0f))
}
