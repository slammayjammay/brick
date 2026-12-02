package io.scottmckenzie.brick.gesture

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GestureTimerTest {

    private val holdMs = 400L
    private val hold = listOf(DirectionType.Hold)

    private fun TestScope.advanceTo(timeMs: Long) {
        advanceTimeBy(timeMs - testScheduler.currentTime)
        runCurrent()
    }

    @Test fun `a resting finger is woken for its hold`() = runTest {
        val press = GesturePress(20f, holdMs, GestureSetType.HOLD_ANYWHERE)
        val events = mutableListOf<GestureEventType>()
        val timer = GestureTimer(backgroundScope, press, events::add)
        press.onDown(0f, 0f, 0L)
        timer.reschedule(0L)

        advanceTo(holdMs - 1)
        assertEquals(emptyList(), events)
        advanceTo(holdMs)
        assertEquals(listOf<GestureEventType>(GestureEventType.PathChanged(hold)), events)
    }

    @Test fun `a resting finger keeps getting repeat ticks`() = runTest {
        val repeat = RepeatType(delayMs = 300L, rateMs = 50L)
        val press = GesturePress(20f, holdMs, GestureSetType(mapOf(emptyList<DirectionType>() to repeat)))
        val events = mutableListOf<GestureEventType>()
        val timer = GestureTimer(backgroundScope, press, events::add)
        press.onDown(0f, 0f, 0L)
        timer.reschedule(0L)

        advanceTo(400L)
        assertEquals(List<GestureEventType>(3) { GestureEventType.RepeatTick(emptyList()) }, events)
    }

    @Test fun `a path change moves the wake to the new hold time`() = runTest {
        val up = listOf(DirectionType.Up)
        val press = GesturePress(20f, holdMs, GestureSetType.HOLD_ANYWHERE)
        val events = mutableListOf<GestureEventType>()
        val timer = GestureTimer(backgroundScope, press, events::add)
        press.onDown(0f, 0f, 0L)
        timer.reschedule(0L)

        advanceTo(200L)
        press.onMove(0f, -30f, 200L)
        timer.reschedule(200L)
        advanceTo(200L + holdMs - 1)
        assertEquals(emptyList(), events)
        advanceTo(200L + holdMs)
        assertEquals(listOf<GestureEventType>(GestureEventType.PathChanged(up + hold)), events)
    }

    @Test fun `a cancelled timer wakes nothing`() = runTest {
        val press = GesturePress(20f, holdMs, GestureSetType.HOLD_ANYWHERE)
        val events = mutableListOf<GestureEventType>()
        val timer = GestureTimer(backgroundScope, press, events::add)
        press.onDown(0f, 0f, 0L)
        timer.reschedule(0L)

        timer.cancel()
        advanceTo(holdMs * 2)
        assertEquals(emptyList(), events)
    }
}
