package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigTomlValidationTest {

    @Test fun `buffer view start and end cells parsed correctly`() {
        val layout = parseOrThrow("""
            [layouts.az.config.grid_weights]
            rows = [0.5, 0.5]
            cols = [0.5, 0.5]
            [layouts.az.buffer]
            view = [[0, 1], [1, 1]]
            [layouts.az.cells.r1c1]
        """).layoutsByName["az"]!!
        assertEquals(LayoutBufferType(CellPositionType(0, 1), CellPositionType(1, 1)), layout.buffer)
    }

    @Test fun `layout without buffer table has null buffer`() {
        val layout = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!
        assertNull(layout.buffer)
    }

    @Test fun `non-default gesture threshold populates global gestureThreshold`() {
        val result = parseOrThrow("""
            [global.layouts_config]
            gesture_threshold = 30
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(30, result.globalLayoutsConfig.gestureThreshold)
    }

    @Test fun `absent gesture threshold leaves global gestureThreshold null`() {
        val result = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertNull(result.globalLayoutsConfig.gestureThreshold)
    }

    // --- cells ---

    @Test fun `a cell name that is not text throws naming the path`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.cells.r0c0]
                name = 1
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.az.cells.r0c0.name"),
            "message was: " + e.message,
        )
    }

    // --- theme colours ---

    @Test fun `theme colour with non-hex digits throws naming the key`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.theme]
                key_bg = "#ZZZZZZZZ"
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("global.layouts_config.theme.key_bg"),
            "message was: " + e.message,
        )
    }

    @Test fun `layout theme colour with non-hex digits throws naming the key`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.config.theme]
                key_fg = "#ff00gg00"
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.az.config.theme.key_fg"),
            "message was: " + e.message,
        )
    }

    @Test fun `theme colour in either hex case parses`() {
        val theme = parseOrThrow("""
            [global.layouts_config.theme]
            key_bg = "#AABBCCFF"
            key_fg = "#112233ff"
            [layouts.az.cells.r0c0]
            center = "a"
        """).globalLayoutsConfig.theme!!
        assertEquals(ColorType(0xaabbccffu), theme.keyBg)
        assertEquals(ColorType(0x112233ffu), theme.keyFg)
    }

    @Test fun `buffer theme colours each land in their own field`() {
        val theme = parseOrThrow("""
            [global.layouts_config.theme]
            buffer_cursor = "#000001ff"
            buffer_goalpost = "#000002ff"
            buffer_goalpost_ends = "#000003ff"
            buffer_highlight = "#000004ff"
            buffer_unfocused_scrim = "#000005ff"
            [layouts.az.cells.r0c0]
            center = "a"
        """).globalLayoutsConfig.theme!!
        assertEquals(ColorType(0x000001ffu), theme.bufferCursor)
        assertEquals(ColorType(0x000002ffu), theme.bufferGoalpost)
        assertEquals(ColorType(0x000003ffu), theme.bufferGoalpostEnds)
        assertEquals(ColorType(0x000004ffu), theme.bufferHighlight)
        assertEquals(ColorType(0x000005ffu), theme.bufferUnfocusedScrim)
    }

    @Test fun `theme colours left out are left unset`() {
        val theme = parseOrThrow("""
            [global.layouts_config.theme]
            key_bg = "#112233ff"
            [layouts.az.cells.r0c0]
            center = "a"
        """).globalLayoutsConfig.theme!!
        assertEquals(PartialLayoutThemeType(keyBg = ColorType(0x112233ffu)), theme)
    }

    // --- cell index bounds ---

    @Test fun `cell row index too long to be an Int throws`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.test.cells.r99999999999c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("toml_cell_name_invalid("),
            "message was: " + e.message,
        )
    }

    @Test fun `cell col index too long to be an Int throws`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.test.cells.r0c99999999999]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("toml_cell_name_invalid("),
            "message was: " + e.message,
        )
    }

    // --- gesture threshold clamping ---

    @Test fun `a usable gesture threshold is left alone`() {
        val result = parseOrThrow("""
            [global.layouts_config]
            gesture_threshold = 25
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(25, result.globalLayoutsConfig.gestureThreshold)
    }

    // --- integer fields written as floats ---

    @Test fun `a whole-numbered float is accepted for a global integer field`() {
        val result = parseOrThrow("""
            [global.layouts_config]
            gesture_threshold = 25.0
            [global.layouts_config.repeat]
            delay = 400.0
            rate = 40.0
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(25, result.globalLayoutsConfig.gestureThreshold)
        val repeat = result.globalLayoutsConfig.repeat!!
        assertEquals(400L, repeat.delayMs)
        assertEquals(40L, repeat.rateMs)
    }

    @Test fun `a fractional global integer field throws naming the path`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config]
                gesture_threshold = 20.5
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("global.layouts_config.gesture_threshold"),
            "message was: " + e.message,
        )
    }

    @Test fun `an unknown display mode throws naming the path`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.config]
                display_mode = "dock"
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.az.config.display_mode"),
            "message was: " + e.message,
        )
    }

    @Test fun `a fractional per-layout integer field throws naming the path`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.config.repeat]
                delay = 40.5
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.az.config.repeat.delay"),
            "message was: " + e.message,
        )
    }

    @Test fun `a fractional per-binding repeat field throws naming the cell`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [layouts.az.cells.r0c0]
                center = { command = "${'$'}Backspace", repeat = { delay = 400.5, rate = 40 } }
            """)
        }
        assertTrue(
            e.message!!.contains("layouts.az.cells.r0c0.center.repeat.delay"),
            "message was: " + e.message,
        )
    }

    @Test fun `a fractional notifier timeout throws naming the path`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.notifier]
                timeout = 2000.5
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("global.layouts_config.notifier.timeout"),
            "message was: " + e.message,
        )
    }

    @Test fun `a wrong-typed integer field throws`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.hold]
                delay = "soon"
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
        assertTrue(
            e.message!!.contains("global.layouts_config.hold.delay"),
            "message was: " + e.message,
        )
    }

    // Regression guard for the silent case D6 fixes: a fractional
    // gesture_threshold used to parse fine, with the field left null and
    // then dropped from the file by the next save. It must now throw.
    @Test fun `a fractional gesture threshold no longer parses to a null field`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config]
                gesture_threshold = 20.5
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

}
