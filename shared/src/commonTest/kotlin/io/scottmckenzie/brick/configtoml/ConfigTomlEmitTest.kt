package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.config.resolveOrThrow
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigTomlEmitTest {

    private fun readRealConfig(): String =
        SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()

    // Parses a snippet, emits it, and asserts the emitted text parses back
    // to the same config.
    private fun assertRoundTrips(toml: String): PartialConfigType {
        val parsed = parseOrThrow(toml)
        val emitted = ConfigToml.emit(parsed)
        assertEquals(parsed, parseOrThrow(emitted), emitted)
        return parsed
    }

    // --- real config ---

    @Test fun `real config round trips`() {
        assertRoundTrips(readRealConfig())
    }

    @Test fun `real config emit is stable`() {
        val config = parseOrThrow(readRealConfig())
        val emitted = ConfigToml.emit(config)
        assertEquals(
            emitted,
            ConfigToml.emit(parseOrThrow(emitted)),
        )
    }

    // --- layout names ---

    @Test fun `layout names are written back as table keys in order`() {
        val config = assertRoundTrips("""
            [layouts.zeta.cells.r0c0]
            center = "z"

            [layouts.alpha.cells.r0c0]
            center = "a"
        """)
        val emitted = ConfigToml.emit(config)
        val zeta = emitted.indexOf("[layouts.zeta.cells.r0c0]")
        val alpha = emitted.indexOf("[layouts.alpha.cells.r0c0]")
        assertTrue(zeta >= 0 && alpha > zeta, emitted)
    }

    // --- binding forms ---

    @Test fun `bare string binding round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = "h"
        """)
    }

    // An Insert whose text reads back as a command has to keep the Insert
    // command when written, or the key would run that command on reload. The
    // command emitter does that, so the binding still writes as a bare string.
    @Test fun `Insert of command-like text round trips as a bare string`() {
        val toml = """
            [layouts.test.cells.r0c0]
            center = "${'$'}Insert:${'$'}Copy"
        """
        val parsed = assertRoundTrips(toml)
        val cell = parsed.layoutsByName["test"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("", ImeCommandType.Insert("${'$'}Copy")),
            cell.gestures[emptyList()],
        )
        val emitted = ConfigToml.emit(parsed)
        assertTrue(
            emitted.contains("""center = "${'$'}Insert:${'$'}Copy""""),
            emitted,
        )
    }

    @Test fun `table binding with label and repeat true round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = { label = "del", command = "${'$'}Backspace", repeat = true }
        """)
    }

    @Test fun `repeat with delay and rate round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = { command = "${'$'}Backspace", repeat = { delay = 400, rate = 40 } }
        """)
    }

    @Test fun `repeat with only delay round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = { command = "a", repeat = { delay = 200 } }
        """)
    }

    @Test fun `sequence binding round trips as array form`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = ["${'$'}SelectAllText", "${'$'}Backspace"]
        """)
    }

    @Test fun `labeled sequence binding round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = { label = "go", command = ["${'$'}SelectAllText", "${'$'}Backspace"] }
        """)
    }

    @Test fun `labeled command binding round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            up = { label = "shift", command = "${'$'}SwitchLayout:upper:1" }
        """)
    }

    @Test fun `insert with label differing from text round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = { command = " ", label = "space" }
        """)
    }

    // --- cells ---

    @Test fun `cell-level label round trips`() {
        assertRoundTrips("""
            [layouts.test.cells.r0c0]
            label = "cross"
            left = { label = "back", command = "${'$'}CursorMove:-1", repeat = true }
        """)
    }

    @Test fun `cell with a label and no gestures round trips`() {
        val parsed = assertRoundTrips("""
            [layouts.test.cells.r0c0]
            label = "blank"
        """)
        assertEquals(PartialKeyCellType(emptyMap(), "blank"), parsed.layoutsByName["test"]!!.cells[0][0])
        resolveOrThrow(parsed)
    }

    @Test fun `cell name round trips and is written first`() {
        val parsed = assertRoundTrips("""
            [layouts.test.cells.r0c0]
            label = "cross"
            center = "a"
            name = "azspace"
        """)
        assertEquals("azspace", parsed.layoutsByName["test"]!!.cells[0][0].name)
        val emitted = ConfigToml.emit(parsed)
        assertTrue("[layouts.test.cells.r0c0]\nname = \"azspace\"\nlabel = \"cross\"\n" in emitted, emitted)
    }

    @Test fun `cell with only a name round trips`() {
        val parsed = assertRoundTrips("""
            [layouts.test.cells.r0c0]
            name = "spare"
            [layouts.test.cells.r0c1]
            center = "a"
        """)
        assertEquals(PartialKeyCellType(name = "spare"), parsed.layoutsByName["test"]!!.cells[0][0])
        assertTrue("name = \"spare\"" in ConfigToml.emit(parsed))
        resolveOrThrow(parsed)
    }

    @Test fun `grid with a blank bottom-right cell preserves dimensions`() {
        val parsed = assertRoundTrips("""
            [layouts.test.cells.r0c0]
            center = "a"
            [layouts.test.cells.r2c1]
        """)
        val grid = parsed.layoutsByName["test"]!!.cells
        assertEquals(3, grid.size)
        assertEquals(2, grid[0].size)
    }

    @Test fun `layout with an all-empty cells grid round trips`() {
        val parsed = assertRoundTrips("""
            [layouts.test.cells.r1c1]
        """)
        val grid = parsed.layoutsByName["test"]!!.cells
        assertEquals(2, grid.size)
        assertEquals(2, grid[0].size)
        assertEquals(PartialKeyCellType(), grid[1][1])
    }

    @Test fun `a layout with no cells or settings is emitted`() {
        val config = PartialConfigType(
            globalLayoutsConfig = PartialLayoutConfigType(),
            layouts = listOf(
                PartialLayoutType(name = "first", cells = listOf(listOf(PartialKeyCellType(), PartialKeyCellType()))),
                PartialLayoutType(name = "bare", cells = emptyList()),
            ),
        )
        assertEquals(config, parseOrThrow(ConfigToml.emit(config)))
    }

    @Test fun `a layout written as only its table header round trips`() {
        val parsed = assertRoundTrips("[layouts.bare]")
        assertEquals(listOf("bare"), parsed.layouts.map { it.name })
    }

    @Test fun `a layout with settings but no cells is emitted`() {
        val config = PartialConfigType(
            globalLayoutsConfig = PartialLayoutConfigType(),
            layouts = listOf(
                PartialLayoutType(
                    name = "settings_only",
                    config = PartialLayoutConfigType(gestureThreshold = 25),
                    cells = emptyList(),
                ),
            ),
        )
        assertEquals(config, parseOrThrow(ConfigToml.emit(config)))
    }

    // --- config sections ---

    @Test fun `layout config sections round trip`() {
        assertRoundTrips("""
            [layouts.test.config]
            gesture_threshold = 25
            hold = { delay = 400 }
            repeat = { delay = 400, rate = 40 }
            [layouts.test.config.grid_weights]
            rows = [0.5, 0.5]
            cols = [0.3, 0.7]
            [layouts.test.config.geometry]
            left = 0.0
            lift = 0.1
            width = 1.0
            height = 0.5
            [layouts.test.config.theme]
            container_bg = "#101010ff"
            key_fg = "#8fa8c2ff"
            buffer_cursor = "#000001ff"
            buffer_goalpost = "#000002ff"
            buffer_goalpost_ends = "#000003ff"
            buffer_highlight = "#000004ff"
            buffer_unfocused_scrim = "#000005ff"
            [layouts.test.config.vibrate]
            action_start = "GestureThresholdActivate"
            action_choose = "KeyboardTap"
            [layouts.test.config.notifier]
            position = [0.0, 0.5, 1.0, 1.0]
            timeout = 3000
            [layouts.test.config.overlay]
            position = [0.5, 0.5, 1.0, 1.0]
            [layouts.test.cells.r0c0]
            center = "a"
            [layouts.test.cells.r1c1]
        """)
    }

    @Test fun `tables keep only the fields they set`() {
        val toml = """
            [layouts.test.config.theme]
            key_bg = "#112233ff"
            [layouts.test.config.notifier]
            timeout = 3000
            [layouts.test.config.overlay]
            [layouts.test.config.geometry]
            height = 0.4
            [layouts.test.cells.r0c0]
            center = "a"
        """
        assertRoundTrips(toml)
        val emitted = ConfigToml.emit(parseOrThrow(toml))
        assertTrue("[layouts.test.config.theme]\nkey_bg = \"#112233ff\"\n\n" in emitted, emitted)
        assertTrue("[layouts.test.config.notifier]\ntimeout = 3000\n\n" in emitted, emitted)
        assertTrue("[layouts.test.config.geometry]\nheight = 0.4\n\n" in emitted, emitted)
        assertTrue("[layouts.test.config.overlay]\n\n" in emitted, emitted)
    }

    @Test fun `global config sections round trip`() {
        assertRoundTrips("""
            [global.layouts_config]
            gesture_threshold = 30
            [global.layouts_config.geometry]
            left = 0.1
            lift = 0.0
            width = 0.8
            height = 0.6
            [global.layouts_config.vibrate]
            action_choose = "KeyboardTap"
            [layouts.test.cells.r0c0]
            center = "a"
        """)
    }

    @Test fun `config_when overrides round trip`() {
        val parsed = assertRoundTrips("""
            [global.layouts_config_when.orientation_landscape]
            gesture_threshold = 30
            [global.layouts_config_when.orientation_landscape.geometry]
            height = 0.8
            [layouts.test.config_when.orientation_portrait.grid_weights]
            cols = [0.4, 0.6]
            [layouts.test.config_when.orientation_landscape.vibrate]
            action_start = ""
            [layouts.test.cells.r0c0]
            center = "a"
            [layouts.test.cells.r0c1]
            center = "b"
        """)
        assertEquals(setOf(OrientationType.LANDSCAPE), parsed.globalLayoutsConfigWhen.keys)
        assertEquals(
            setOf(OrientationType.PORTRAIT, OrientationType.LANDSCAPE),
            parsed.layoutsByName.getValue("test").configWhen.keys,
        )
    }

    @Test fun `an override that sets nothing round trips`() {
        val toml = """
            [layouts.test.config_when.orientation_landscape]
            [layouts.test.cells.r0c0]
            center = "a"
        """
        val parsed = assertRoundTrips(toml)
        assertEquals(
            mapOf(OrientationType.LANDSCAPE to PartialLayoutConfigType()),
            parsed.layoutsByName.getValue("test").configWhen,
        )
    }

    // --- root config ---

    @Test fun `on_host_field_detect rules round trip`() {
        assertRoundTrips("""
            [config.on_host_field_detect]
            any = { commands = "${'$'}SwitchLayout:az" }
            dates = { kind = "integer", enter = "next", capitalization = "none", lines = "unknown", visibility = "visible", platform_extras = ["android_datetime", "android_date"], commands = ["${'$'}SwitchLayout:numbers"] }
            [config.on_host_field_detect."needs quotes"]
            kind = "email"
            commands = "${'$'}SwitchLayout:az"
            [layouts.test.cells.r0c0]
            center = "a"
        """)
    }

    @Test fun `on_host_field_detect rules are written in file order, one per line`() {
        val emitted = ConfigToml.emit(parseOrThrow("""
            [config.on_host_field_detect]
            b = { commands = "${'$'}SwitchLayout:az" }
            a = { kind = "text", commands = "${'$'}SwitchLayout:az" }
            [layouts.test.cells.r0c0]
            center = "a"
        """))
        assertTrue(
            emitted.contains(
                "[config.on_host_field_detect]\n" +
                    "b = { commands = [ \"${'$'}SwitchLayout:az\" ] }\n" +
                    "a = { kind = \"text\", commands = [ \"${'$'}SwitchLayout:az\" ] }\n",
            ),
            emitted,
        )
    }
}
