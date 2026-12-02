package io.scottmckenzie.brick.gesture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GestureSetTypeTest {

    private fun gestureSet(vararg paths: GestureType) = GestureSetType(paths.toSet())

    @Test fun `no hold branch in empty gesture map`() {
        assert(!GestureSetType(emptySet<GestureType>()).continuesIntoHold(emptyList()))
    }

    @Test fun `no hold branch when map has only non-hold keys`() {
        val m = gestureSet(emptyList(), listOf(DirectionType.Up))
        assert(!m.continuesIntoHold(emptyList()))
    }

    @Test fun `center_hold key produces hold branch from empty path`() {
        val m = gestureSet(listOf(DirectionType.Hold))
        assert(m.continuesIntoHold(emptyList()))
    }

    @Test fun `up_hold key produces no hold branch from empty path`() {
        val m = gestureSet(listOf(DirectionType.Up, DirectionType.Hold))
        assert(!m.continuesIntoHold(emptyList()))
    }

    @Test fun `up_hold key produces hold branch from Up path`() {
        val m = gestureSet(listOf(DirectionType.Up, DirectionType.Hold))
        assert(m.continuesIntoHold(listOf(DirectionType.Up)))
    }

    @Test fun `up_hold_down key still matches hold branch at Up path`() {
        val m = gestureSet(listOf(DirectionType.Up, DirectionType.Hold, DirectionType.Down))
        assert(m.continuesIntoHold(listOf(DirectionType.Up)))
    }

    @Test fun `hold branch is path-specific -- center hold does not match from Up path`() {
        val m = gestureSet(emptyList(), listOf(DirectionType.Hold))
        assert(!m.continuesIntoHold(listOf(DirectionType.Up)))
    }

    @Test fun `hold anywhere continues every path into a hold`() {
        assertTrue(GestureSetType.HOLD_ANYWHERE.continuesIntoHold(emptyList()))
        assertTrue(GestureSetType.HOLD_ANYWHERE.continuesIntoHold(listOf(DirectionType.Up, DirectionType.Left)))
    }

    @Test fun `hold anywhere has no repeats`() =
        assertNull(GestureSetType.HOLD_ANYWHERE.repeatFor(emptyList()))

    @Test fun `repeat is looked up by exact path`() {
        val repeat = RepeatType(delayMs = 300L, rateMs = 50L)
        val set = GestureSetType(mapOf(listOf(DirectionType.Up) to repeat, emptyList<DirectionType>() to null))
        assertEquals(repeat, set.repeatFor(listOf(DirectionType.Up)))
        assertNull(set.repeatFor(emptyList()))
        assertNull(set.repeatFor(listOf(DirectionType.Up, DirectionType.Hold)))
    }
}
