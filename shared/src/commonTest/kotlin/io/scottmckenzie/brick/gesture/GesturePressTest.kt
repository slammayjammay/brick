package io.scottmckenzie.brick.gesture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GesturePressTest {

    private val holdMs = 400L

    private fun logic(gestures: GestureSetType = GestureSetType.HOLD_ANYWHERE) =
        GesturePress(20f, holdMs, gestures)

    @Test fun `down then up at center commits the empty path`() {
        val g = logic()
        assertEquals(GestureEventType.Started, g.onDown(0f, 0f, 0L))
        assertEquals(
            GestureEventType.Released(emptyList()),
            g.onUp(0f, 0f, 0L),
        )
    }

    @Test fun `down, up, release commits the swiped path`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up)),
            g.onMove(0f, -30f, 0L),
        )
        assertEquals(
            GestureEventType.Released(listOf(DirectionType.Up)),
            g.onUp(0f, -30f, 0L),
        )
    }

    @Test fun `move reports only when the resolved path changes`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertNull(g.onMove(5f, 0f, 0L))
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up)),
            g.onMove(0f, -30f, 0L),
        )
        assertNull(g.onMove(0f, -50f, 0L))
    }

    // The bug this whole change targets: an interrupted touch must end the
    // gesture, and must not be mistaken for a clean release.
    @Test fun `cancel mid-gesture ends without committing`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertEquals(GestureEventType.Cancelled, g.onCancel())
    }

    @Test fun `cancel cannot be followed by a commit`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(GestureEventType.Cancelled, g.onCancel())
        assertNull(g.onUp(0f, -30f, 0L))
    }

    // "A release can never be captured before a press."
    @Test fun `release before a press is ignored, then a real press works`() {
        val g = logic()
        assertNull(g.onUp(0f, 0f, 0L))
        assertEquals(GestureEventType.Started, g.onDown(0f, 0f, 0L))
        assertEquals(
            GestureEventType.Released(emptyList()),
            g.onUp(0f, 0f, 0L),
        )
    }

    @Test fun `move and cancel before a press are ignored`() {
        val g = logic()
        assertNull(g.onMove(0f, -30f, 0L))
        assertNull(g.onCancel())
    }

    @Test fun `gesture ends exactly once -- later events do nothing`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(
            GestureEventType.Released(emptyList()),
            g.onUp(0f, 0f, 0L),
        )
        assertNull(g.onUp(0f, 0f, 0L))
        assertNull(g.onCancel())
        assertNull(g.onMove(0f, -30f, 0L))
    }

    @Test fun `a second down does not restart an active gesture`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertNull(g.onDown(100f, 100f, 0L))
        // Still measured from the first down, so a small move stays at rest.
        assertNull(g.onMove(5f, 0f, 0L))
    }

    // Path-building cases: segments are measured from the press point,
    // then from each committed pivot.

    @Test fun `displacement below threshold adds no segment`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertNull(g.onMove(5f, 0f, 0L))
    }

    @Test fun `a continued direction stays a single segment`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up)),
            g.onMove(0f, -30f, 0L),
        )
        assertNull(g.onMove(0f, -60f, 0L))
    }

    @Test fun `an L-shaped gesture is two segments`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertEquals(
            GestureEventType.PathChanged(
                listOf(DirectionType.Up, DirectionType.Right),
            ),
            g.onMove(30f, -30f, 0L),
        )
    }

    @Test fun `reversing direction appends the opposite segment`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertEquals(
            GestureEventType.PathChanged(
                listOf(DirectionType.Up, DirectionType.Down),
            ),
            g.onMove(0f, 0f, 0L),
        )
    }

    @Test fun `three segments accumulate in order`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, 30f, 0L)    // Down
        g.onMove(30f, 30f, 0L)   // Down, Right
        assertEquals(
            GestureEventType.PathChanged(
                listOf(DirectionType.Down, DirectionType.Right, DirectionType.Up),
            ),
            g.onMove(30f, 0f, 0L),
        )
    }

    // --- hold ---

    @Test fun `resting for the hold delay after the down appends Hold`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertNull(g.onTick(holdMs - 1))
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Hold)),
            g.onTick(holdMs),
        )
    }

    @Test fun `the hold delay counts from the last path change`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 300L)
        assertNull(g.onTick(holdMs))
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up, DirectionType.Hold)),
            g.onTick(300L + holdMs),
        )
    }

    @Test fun `moving on without changing the path does not restart the hold delay`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        g.onMove(0f, -60f, 200L)
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up, DirectionType.Hold)),
            g.onTick(holdMs),
        )
    }

    @Test fun `a move past the hold time appends Hold before the move`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Hold, DirectionType.Right)),
            g.onMove(30f, 0f, holdMs),
        )
    }

    @Test fun `a release past the hold time commits the Hold`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertEquals(
            GestureEventType.Released(listOf(DirectionType.Up, DirectionType.Hold)),
            g.onUp(0f, -30f, holdMs),
        )
    }

    @Test fun `hold is included in committed path`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        g.onTick(holdMs)
        assertEquals(
            GestureEventType.Released(listOf(DirectionType.Up, DirectionType.Hold)),
            g.onUp(0f, -30f, holdMs + 1),
        )
    }

    @Test fun `hold followed by move extends path`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        g.onTick(holdMs)
        assertEquals(
            GestureEventType.PathChanged(
                listOf(DirectionType.Up, DirectionType.Hold, DirectionType.Right),
            ),
            g.onMove(30f, -30f, holdMs + 1),
        )
    }

    @Test fun `a rest holds only once`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onTick(holdMs)
        assertEquals(null, g.holdDueAt)
        assertNull(g.onTick(holdMs * 3))
    }

    @Test fun `a new direction after a hold starts a new rest`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onTick(holdMs)
        g.onMove(30f, 0f, 500L)
        assertEquals(500L + holdMs, g.holdDueAt)
    }

    @Test fun `no hold when no gesture continues the path into a hold`() {
        val g = logic(GestureSetType(setOf(listOf(DirectionType.Up, DirectionType.Hold))))
        g.onDown(0f, 0f, 0L)
        assertEquals(null, g.holdDueAt)
        assertNull(g.onTick(holdMs))
        g.onMove(0f, -30f, holdMs)
        assertEquals(holdMs * 2, g.holdDueAt)
    }

    @Test fun `a hold is checked against the path so far`() {
        val g = logic(GestureSetType(setOf(listOf(DirectionType.Up, DirectionType.Hold))))
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertEquals(
            GestureEventType.PathChanged(listOf(DirectionType.Up, DirectionType.Hold)),
            g.onTick(holdMs),
        )
    }

    @Test fun `holdDueAt is null before a press and after it ends`() {
        val g = logic()
        assertEquals(null, g.holdDueAt)
        g.onDown(0f, 0f, 0L)
        assertEquals(holdMs, g.holdDueAt)
        g.onUp(0f, 0f, 10L)
        assertEquals(null, g.holdDueAt)
    }

    @Test fun `tick after gesture ends returns nothing`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        g.onUp(0f, 0f, 0L)
        assertNull(g.onTick(holdMs))
    }

    @Test fun `tick before press returns nothing`() {
        val g = logic()
        assertNull(g.onTick(holdMs))
    }

    // --- repeat ---

    private val repeat = RepeatType(delayMs = 300L, rateMs = 50L)

    private val holdFromDown = listOf(DirectionType.Hold)

    private fun repeatingLogic(vararg gestures: Pair<GestureType, RepeatType?>) =
        GesturePress(20f, holdMs, GestureSetType(gestures.toMap()))

    @Test fun `a repeating tap ticks after the delay, then at the rate`() {
        val g = repeatingLogic(emptyList<DirectionType>() to repeat)
        g.onDown(0f, 0f, 0L)
        assertEquals(300L, g.nextDueAt)
        assertNull(g.onTick(299L))
        assertEquals(GestureEventType.RepeatTick(emptyList()), g.onTick(300L))
        assertEquals(350L, g.nextDueAt)
        assertEquals(GestureEventType.RepeatTick(emptyList()), g.onTick(350L))
        assertEquals(400L, g.nextDueAt)
    }

    @Test fun `the repeat starts when its path is reached`() {
        val g = repeatingLogic(listOf(DirectionType.Up) to repeat)
        g.onDown(0f, 0f, 0L)
        assertNull(g.nextDueAt)
        g.onMove(0f, -30f, 100L)
        assertEquals(400L, g.repeatDueAt)
        assertEquals(GestureEventType.RepeatTick(listOf(DirectionType.Up)), g.onTick(400L))
    }

    @Test fun `moving on without changing the path keeps the repeat going`() {
        val g = repeatingLogic(listOf(DirectionType.Up) to repeat)
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        assertNull(g.onMove(0f, -60f, 200L))
        assertEquals(300L, g.repeatDueAt)
    }

    @Test fun `a new direction ends the repeat`() {
        val g = repeatingLogic(listOf(DirectionType.Up) to repeat)
        g.onDown(0f, 0f, 0L)
        g.onMove(0f, -30f, 0L)
        g.onTick(300L)
        g.onMove(30f, -30f, 320L)
        assertNull(g.repeatDueAt)
        assertNull(g.onTick(350L))
    }

    @Test fun `a move never reports a repeat tick, even past its due time`() {
        val g = repeatingLogic(emptyList<DirectionType>() to repeat)
        g.onDown(0f, 0f, 0L)
        assertNull(g.onMove(5f, 0f, 500L))
        assertEquals(GestureEventType.RepeatTick(emptyList()), g.onTick(300L))
    }

    @Test fun `releasing ends the repeat without a tick`() {
        val g = repeatingLogic(emptyList<DirectionType>() to repeat)
        g.onDown(0f, 0f, 0L)
        assertEquals(GestureEventType.Released(emptyList()), g.onUp(0f, 0f, 310L))
        assertNull(g.repeatDueAt)
        assertNull(g.onTick(310L))
    }

    @Test fun `when a hold and a repeat are both due the hold lands and ends the repeat`() {
        val g = repeatingLogic(emptyList<DirectionType>() to repeat, holdFromDown to null)
        g.onDown(0f, 0f, 0L)
        assertEquals(GestureEventType.PathChanged(listOf(DirectionType.Hold)), g.onTick(holdMs))
        assertNull(g.repeatDueAt)
    }

    @Test fun `a path reached by a hold starts its own repeat at the hold time`() {
        val g = repeatingLogic(holdFromDown to repeat)
        g.onDown(0f, 0f, 0L)
        g.onTick(holdMs)
        assertEquals(holdMs + 300L, g.repeatDueAt)
    }

    @Test fun `nextDueAt is the repeat when it comes before the hold`() {
        val g = repeatingLogic(emptyList<DirectionType>() to repeat, holdFromDown to null)
        g.onDown(0f, 0f, 0L)
        assertEquals(300L, g.nextDueAt)
    }

    @Test fun `nextDueAt is the hold when it comes before the repeat`() {
        val g = repeatingLogic(emptyList<DirectionType>() to RepeatType(holdMs + 100L, 50L), holdFromDown to null)
        g.onDown(0f, 0f, 0L)
        assertEquals(holdMs, g.nextDueAt)
    }

    // --- tickUntil ---

    @Test fun `tickUntil reports each due hold and repeat in order`() {
        val g = repeatingLogic(holdFromDown to repeat)
        g.onDown(0f, 0f, 0L)
        assertEquals(
            listOf(
                GestureEventType.PathChanged(holdFromDown),
                GestureEventType.RepeatTick(holdFromDown),
                GestureEventType.RepeatTick(holdFromDown),
            ),
            g.tickUntil(holdMs + 350L),
        )
    }

    @Test fun `tickUntil reports nothing before anything is due`() {
        val g = logic()
        g.onDown(0f, 0f, 0L)
        assertEquals(emptyList(), g.tickUntil(holdMs - 1))
    }
}
