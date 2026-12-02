package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FingerPathTest {

    private val motion = FingerMotionType(
        swipeDistanceDp = 60f,
        moveMs = 200L,
        pressLingerMs = 100L,
        turnLingerMs = 50L,
        releaseLingerMs = 300L,
        holdMarginMs = 150L,
    )
    private val holdDelayMs = 400L

    private fun path(vararg directions: DirectionType) = FingerPath(directions.toList(), holdDelayMs, motion)

    private fun keyframes(vararg directions: DirectionType) = path(*directions).keyframes

    private fun frame(timeMs: Long, xDp: Float, yDp: Float) =
        FingerKeyframeType(timeMs, FingerOffsetType(xDp, yDp))

    @Test fun `a tap rests at the center, then lifts`() {
        assertEquals(listOf(frame(0, 0f, 0f), frame(100, 0f, 0f)), keyframes())
    }

    @Test fun `a swipe moves out, then rests before lifting`() {
        assertEquals(
            listOf(frame(0, 0f, 0f), frame(100, 0f, 0f), frame(300, 60f, 0f), frame(600, 60f, 0f)),
            keyframes(DirectionType.Right),
        )
    }

    @Test fun `each direction moves the matching way`() {
        assertEquals(FingerOffsetType(0f, -60f), keyframes(DirectionType.Up).last().offset)
        assertEquals(FingerOffsetType(0f, 60f), keyframes(DirectionType.Down).last().offset)
        assertEquals(FingerOffsetType(-60f, 0f), keyframes(DirectionType.Left).last().offset)
    }

    @Test fun `a turn rests between the two directions`() {
        assertEquals(
            listOf(
                frame(0, 0f, 0f), frame(100, 0f, 0f),
                frame(300, 60f, 0f), frame(350, 60f, 0f),
                frame(550, 0f, 0f), frame(850, 0f, 0f),
            ),
            keyframes(DirectionType.Right, DirectionType.Left),
        )
    }

    @Test fun `each direction moves on from where the last one stopped`() {
        assertEquals(
            FingerOffsetType(60f, -60f),
            keyframes(DirectionType.Up, DirectionType.Right).last().offset,
        )
    }

    @Test fun `a hold rests in place for the hold delay plus the margin`() {
        assertEquals(
            listOf(
                frame(0, 0f, 0f), frame(100, 0f, 0f),
                frame(300, -60f, 0f),
                frame(850, -60f, 0f),
                frame(1050, -60f, 60f), frame(1350, -60f, 60f),
            ),
            keyframes(DirectionType.Left, DirectionType.Hold, DirectionType.Down),
        )
    }

    @Test fun `a hold at the end lifts right after it`() {
        assertEquals(
            listOf(frame(0, 0f, 0f), frame(100, 0f, 0f), frame(650, 0f, 0f)),
            keyframes(DirectionType.Hold),
        )
    }

    @Test fun `the finger is down until the last keyframe, where it lifts`() {
        val swipe = path(DirectionType.Right)
        assertEquals(600L, swipe.durationMs)
        assertEquals(FingerOffsetType(60f, 0f), swipe.liftOffset)
    }

    // --- finger position ---

    private val swipe = path(DirectionType.Right)

    @Test fun `the finger is up before the press`() {
        assertNull(swipe.fingerAt(-1))
    }

    @Test fun `the finger is down at the center at the press`() {
        assertEquals(FingerOffsetType(0f, 0f), swipe.fingerAt(0))
    }

    @Test fun `the finger moves at a steady speed between keyframes`() {
        assertEquals(FingerOffsetType(15f, 0f), swipe.fingerAt(150))
        assertEquals(FingerOffsetType(45f, 0f), swipe.fingerAt(250))
    }

    @Test fun `the finger stays put while resting`() {
        assertEquals(FingerOffsetType(60f, 0f), swipe.fingerAt(450))
    }

    @Test fun `the finger is up from the last keyframe on`() {
        assertEquals(FingerOffsetType(60f, 0f), swipe.fingerAt(599))
        assertNull(swipe.fingerAt(600))
        assertNull(swipe.fingerAt(10_000))
    }
}
