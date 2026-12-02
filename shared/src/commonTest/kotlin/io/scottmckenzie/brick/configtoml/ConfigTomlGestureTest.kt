package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigTomlGestureTest {

    // --- repeat config ---

    @Test fun `center repeat attaches repeat to center binding`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "${'$'}Backspace", repeat = { delay = 400, rate = 40 } }
        """).layoutsByName["test"]!!.cells[0][0]
        val binding = slot.gestures[emptyList()]!!
        assertEquals(ImeCommandType.Backspace, binding.action)
        val repeat0 = binding.repeat!!
        assertEquals(400L, repeat0.delayMs)
        assertEquals(40L, repeat0.rateMs)
    }

    @Test fun `direction repeat attaches to correct path`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up = { command = "u", repeat = { delay = 300, rate = 50 } }
        """).layoutsByName["test"]!!.cells[0][0]
        val binding = slot.gestures[listOf(DirectionType.Up)]!!
        assertEquals(ImeCommandType.Insert("u"), binding.action)
        val repeat1 = binding.repeat!!
        assertEquals(300L, repeat1.delayMs)
        assertEquals(50L, repeat1.rateMs)
    }

    @Test fun `compound gesture repeat attaches to correct path`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up_right = { command = "b", repeat = { delay = 500, rate = 100 } }
        """).layoutsByName["test"]!!.cells[0][0]
        val binding = slot.gestures[listOf(DirectionType.Up, DirectionType.Right)]!!
        assertEquals(ImeCommandType.Insert("b"), binding.action)
        val repeat2 = binding.repeat!!
        assertEquals(500L, repeat2.delayMs)
        assertEquals(100L, repeat2.rateMs)
    }

    @Test fun `empty repeat table produces PartialRepeatType with null delay and rate`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = {} }
        """).layoutsByName["test"]!!.cells[0][0]
        val repeat = slot.gestures[emptyList()]!!.repeat!!
        assertNull(repeat.delayMs)
        assertNull(repeat.rateMs)
    }

    @Test fun `cell without repeat has null repeat on binding`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = "a"
        """).layoutsByName["test"]!!.cells[0][0]
        assertNull(slot.gestures[emptyList()]!!.repeat)
    }

    @Test fun `multiple repeats on same cell attach independently`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = { delay = 400, rate = 40 } }
            up = { command = "u", repeat = { delay = 300, rate = 50 } }
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(400L, slot.gestures[emptyList()]!!.repeat!!.delayMs)
        assertEquals(300L, slot.gestures[listOf(DirectionType.Up)]!!.repeat!!.delayMs)
    }

    // --- gesture parsing ---

    @Test fun `center gesture produces empty path`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = "a"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(PartialKeybindingType("a", ImeCommandType.Insert("a")), slot.gestures[emptyList()])
    }

    @Test fun `simple swipe parses correctly`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up = "u"
            down = "d"
            left = "l"
            right = "r"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(PartialKeybindingType("u", ImeCommandType.Insert("u")), slot.gestures[listOf(DirectionType.Up)])
        assertEquals(PartialKeybindingType("d", ImeCommandType.Insert("d")), slot.gestures[listOf(DirectionType.Down)])
        assertEquals(PartialKeybindingType("l", ImeCommandType.Insert("l")), slot.gestures[listOf(DirectionType.Left)])
        assertEquals(PartialKeybindingType("r", ImeCommandType.Insert("r")), slot.gestures[listOf(DirectionType.Right)])
    }

    @Test fun `compound gesture parses correctly`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up_down = "y"
            left_up = "ch"
            down_right_up_left = "!"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(PartialKeybindingType("y", ImeCommandType.Insert("y")), slot.gestures[listOf(DirectionType.Up, DirectionType.Down)])
        assertEquals(PartialKeybindingType("ch", ImeCommandType.Insert("ch")), slot.gestures[listOf(DirectionType.Left, DirectionType.Up)])
        assertEquals(PartialKeybindingType("!", ImeCommandType.Insert("!")), slot.gestures[listOf(
            DirectionType.Down, DirectionType.Right, DirectionType.Up, DirectionType.Left,
        )])
    }

    @Test fun `two raw keys resolving to the same path throw naming the key`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.test.cells.r0c0]
                up = "a"
                center_up = "b"
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.test.cells.r0c0.center_up"),
            "message was: " + e.message,
        )
    }

    @Test fun `a hold deeper in a repeating path's branch is allowed`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up = { command = "u", repeat = true }
            up_left_hold = "a"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("a", ImeCommandType.Insert("a")),
            slot.gestures[listOf(DirectionType.Up, DirectionType.Left, DirectionType.Hold)],
        )
    }

    // --- hold gesture parsing ---

    @Test fun `center_hold key parses to Hold path`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center_hold = "x"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("x", ImeCommandType.Insert("x")),
            slot.gestures[listOf(DirectionType.Hold)],
        )
    }

    @Test fun `up_hold key parses to Up then Hold path`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up_hold = "x"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("x", ImeCommandType.Insert("x")),
            slot.gestures[listOf(DirectionType.Up, DirectionType.Hold)],
        )
    }

    @Test fun `hold in middle of path parses correctly`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            up_hold_down = "x"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("x", ImeCommandType.Insert("x")),
            slot.gestures[listOf(DirectionType.Up, DirectionType.Hold, DirectionType.Down)],
        )
    }

    @Test fun `hold_up key and center_hold_up key produce identical paths`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center_hold_up = "a"
        """).layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("a", ImeCommandType.Insert("a")),
            slot.gestures[listOf(DirectionType.Hold, DirectionType.Up)],
        )
    }

    // --- hold delay config ---

    @Test fun `hold delay parsed from per-layout config`() {
        val result = parseOrThrow("""
            [layouts.az.config.hold]
            delay = 400
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(400L, result.layoutsByName["az"]!!.config.hold?.delay)
    }

    @Test fun `hold delay parsed from global config`() {
        val result = parseOrThrow("""
            [global.layouts_config.hold]
            delay = 500
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(500L, result.globalLayoutsConfig.hold?.delay)
    }

    @Test fun `absent hold delay leaves holdDelayMs null in layout and global`() {
        val result = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertNull(result.layoutsByName["az"]!!.config.hold?.delay)
        assertNull(result.globalLayoutsConfig.hold?.delay)
    }

    @Test fun `per-layout hold delay is independent of global`() {
        val result = parseOrThrow("""
            [global.layouts_config.hold]
            delay = 500
            [layouts.az.config.hold]
            delay = 300
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(500L, result.globalLayoutsConfig.hold?.delay)
        assertEquals(300L, result.layoutsByName["az"]!!.config.hold?.delay)
    }

    @Test fun `a usable hold delay is left alone`() {
        val result = parseOrThrow("""
            [global.layouts_config.hold]
            delay = 400
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(400L, result.globalLayoutsConfig.hold?.delay)
    }

    // --- repeat config fallback ---

    @Test fun `repeat = true produces PartialRepeatType with null delay and rate`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = true }
        """).layoutsByName["test"]!!.cells[0][0]
        val repeat = slot.gestures[emptyList()]!!.repeat!!
        assertNull(repeat.delayMs)
        assertNull(repeat.rateMs)
    }

    @Test fun `repeat table with only delay leaves rate null`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = { delay = 200 } }
        """).layoutsByName["test"]!!.cells[0][0]
        val repeat = slot.gestures[emptyList()]!!.repeat!!
        assertEquals(200L, repeat.delayMs)
        assertNull(repeat.rateMs)
    }

    @Test fun `repeat table with only rate leaves delay null`() {
        val slot = parseOrThrow("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = { rate = 30 } }
        """).layoutsByName["test"]!!.cells[0][0]
        val repeat = slot.gestures[emptyList()]!!.repeat!!
        assertNull(repeat.delayMs)
        assertEquals(30L, repeat.rateMs)
    }

    @Test fun `repeat delay and rate parsed from per-layout config`() {
        val result = parseOrThrow("""
            [layouts.az.config.repeat]
            delay = 300
            rate = 25
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(300L, result.layoutsByName["az"]!!.config.repeat?.delayMs)
        assertEquals(25L, result.layoutsByName["az"]!!.config.repeat?.rateMs)
    }

    @Test fun `repeat delay and rate parsed from global config`() {
        val result = parseOrThrow("""
            [global.layouts_config.repeat]
            delay = 400
            rate = 40
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(400L, result.globalLayoutsConfig.repeat?.delayMs)
        assertEquals(40L, result.globalLayoutsConfig.repeat?.rateMs)
    }

    @Test fun `absent repeat config leaves repeatDelayMs and repeatRateMs null`() {
        val result = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertNull(result.layoutsByName["az"]!!.config.repeat?.delayMs)
        assertNull(result.layoutsByName["az"]!!.config.repeat?.rateMs)
        assertNull(result.globalLayoutsConfig.repeat?.delayMs)
        assertNull(result.globalLayoutsConfig.repeat?.rateMs)
    }

    @Test fun `per-layout repeat config is independent of global`() {
        val result = parseOrThrow("""
            [global.layouts_config.repeat]
            delay = 500
            rate = 50
            [layouts.az.config.repeat]
            delay = 200
            rate = 20
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(500L, result.globalLayoutsConfig.repeat?.delayMs)
        assertEquals(50L, result.globalLayoutsConfig.repeat?.rateMs)
        assertEquals(200L, result.layoutsByName["az"]!!.config.repeat?.delayMs)
        assertEquals(20L, result.layoutsByName["az"]!!.config.repeat?.rateMs)
    }

}
