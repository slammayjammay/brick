package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.PartialGeometryType
import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ConfigTomlConfigTest {

    // --- overlay config ---

    @Test fun `overlay absent from layout config is null`() {
        val overlay = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!.config.overlay
        assertNull(overlay)
    }

    @Test fun `overlay position parsed from global config`() {
        val pos = parseOrThrow("""
            [global.layouts_config.overlay]
            position = [0.7, 0.8, 1.0, 1.0]
            [layouts.az.cells.r0c0]
            center = "a"
        """).globalLayoutsConfig.overlay!!.position
        assertEquals(PositionType(0.7f, 0.8f, 1.0f, 1.0f), pos)
    }

    @Test fun `overlay position wrong length throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.overlay]
                position = [0.7, 0.8, 1.0]
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    @Test fun `overlay position stored in global config`() {
        val pos = parseOrThrow("""
            [global.layouts_config.overlay]
            position = [0.5, 0.5, 1.0, 1.0]
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.shift.cells.r0c0]
            center = "A"
        """).globalLayoutsConfig.overlay!!.position
        assertEquals(PositionType(0.5f, 0.5f, 1.0f, 1.0f), pos)
    }

    // --- vibrate config ---

    @Test fun `vibrate absent from layout config is null`() {
        val vibrate = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!.config.vibrate
        assertNull(vibrate)
    }

    @Test fun `vibrate fields parsed from global config`() {
        val vibrate = parseOrThrow("""
            [global.layouts_config.vibrate]
            action_start = "KeyboardTap"
            action_cancel = "VirtualKey"
            action_choose = "LongPress"
            [layouts.az.cells.r0c0]
            center = "a"
        """).globalLayoutsConfig.vibrate!!
        assertEquals(VibrationSettingType.On(VibrationType.KeyboardTap), vibrate.actionStart)
        assertEquals(VibrationSettingType.On(VibrationType.VirtualKey), vibrate.actionCancel)
        assertEquals(VibrationSettingType.On(VibrationType.LongPress), vibrate.actionChoose)
    }

    @Test fun `an unknown vibration name throws naming the key`() {
        val result = ConfigToml.parse("""
            [global.layouts_config.vibrate]
            action_start = "TYPO"
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(
            ConfigParseResultType.Failed(DisplayText.Resource("toml_unknown_vibration", listOf("global.layouts_config.vibrate.action_start", "TYPO"))),
            result,
        )
    }

    @Test fun `vibrate keeps an empty name apart from a missing one through a round trip`() {
        val parsed = parseOrThrow("""
            [global.layouts_config.vibrate]
            action_start = ""
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        val reparsed = parseOrThrow(ConfigToml.emit(parsed))
        assertEquals(PartialLayoutVibrateType(actionStart = VibrationSettingType.Off), reparsed.globalLayoutsConfig.vibrate)
    }

    @Test fun `vibrate per-layout config overrides global`() {
        val result = parseOrThrow("""
            [global.layouts_config.vibrate]
            action_choose = "KeyboardTap"
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.shift.config.vibrate]
            action_choose = "LongPress"
            [layouts.shift.cells.r0c0]
            center = "A"
        """)
        assertEquals(VibrationSettingType.On(VibrationType.KeyboardTap), result.globalLayoutsConfig.vibrate!!.actionChoose)
        assertEquals(VibrationSettingType.On(VibrationType.LongPress), result.layoutsByName["shift"]!!.config.vibrate!!.actionChoose)
    }

    @Test fun `vibrate global config stored in globalLayoutsConfig`() {
        val result = parseOrThrow("""
            [global.layouts_config.vibrate]
            action_start = "KeyboardTap"
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.shift.cells.r0c0]
            center = "A"
        """)
        assertEquals(VibrationSettingType.On(VibrationType.KeyboardTap), result.globalLayoutsConfig.vibrate!!.actionStart)
    }

    // --- geometry ---

    @Test fun `geometry absent leaves layout geometry null`() {
        val keyboardGeometry = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!.config.geometry
        assertNull(keyboardGeometry)
    }

    @Test fun `global geometry stored in globalLayoutsConfig`() {
        val result = parseOrThrow("""
            [global.layouts_config.geometry]
            left = 0.1
            width = 0.8
            height = 0.4
            lift = 0.05
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        val expected = PartialGeometryType(left = 0.1f, width = 0.8f, height = 0.4f, lift = 0.05f)
        assertEquals(expected, result.globalLayoutsConfig.geometry)
    }

    @Test fun `layout geometry overrides global geometry`() {
        val keyboardGeometry = parseOrThrow("""
            [global.layouts_config.geometry]
            left = 0.1
            width = 0.8
            height = 0.4
            lift = 0.0
            [layouts.az.config.geometry]
            left = 0.0
            width = 1.0
            height = 0.35
            lift = 0.0
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!.config.geometry
        assertEquals(
            PartialGeometryType(left = 0.0f, width = 1.0f, height = 0.35f, lift = 0.0f),
            keyboardGeometry,
        )
    }

    @Test fun `layout without its own geometry has null per-layout geometry`() {
        val result = parseOrThrow("""
            [global.layouts_config.geometry]
            left = 0.0
            width = 1.0
            height = 0.5
            lift = 0.0
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.numbers.config.geometry]
            left = 0.1
            width = 0.8
            height = 0.3
            lift = 0.0
            [layouts.numbers.cells.r0c0]
            center = "1"
        """)
        val globalGeometry =
            PartialGeometryType(left = 0.0f, width = 1.0f, height = 0.5f, lift = 0.0f)
        val numbersGeometry =
            PartialGeometryType(left = 0.1f, width = 0.8f, height = 0.3f, lift = 0.0f)
        assertEquals(globalGeometry, result.globalLayoutsConfig.geometry)
        assertNull(result.layoutsByName["az"]!!.config.geometry)
        assertEquals(numbersGeometry, result.layoutsByName["numbers"]!!.config.geometry)
    }

    @Test fun `geometry leaves the fields it does not set unset`() {
        val result = parseOrThrow("""
            [global.layouts_config.geometry]
            height = 0.5
            [layouts.az.cells.r0c0]
            center = "a"
        """)
        assertEquals(PartialGeometryType(height = 0.5f), result.globalLayoutsConfig.geometry)
    }

    @Test fun `geometry left plus width exceeds 1 throws once resolved`() {
        assertFailsWith<IllegalArgumentException> {
            parseAndResolveOrThrow("""
                [global.layouts_config.geometry]
                left = 0.5
                width = 0.6
                height = 0.5
                lift = 0.0
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    @Test fun `geometry height plus lift exceeds 1 throws once resolved`() {
        assertFailsWith<IllegalArgumentException> {
            parseAndResolveOrThrow("""
                [global.layouts_config.geometry]
                left = 0.0
                width = 1.0
                height = 0.7
                lift = 0.4
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    @Test fun `geometry that only breaks once merged with global throws once resolved`() {
        assertFailsWith<IllegalArgumentException> {
            parseAndResolveOrThrow("""
                [global.layouts_config.geometry]
                left = 0.5
                [layouts.az.config.geometry]
                width = 0.8
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    // --- geometry: non-finite numeric literals ---
    // TOML permits `nan`/`inf` float literals and ktoml parses them; every
    // range check in the parser is a plain comparison that NaN passes, so
    // these must be rejected at the value boundary or a broken keyboard
    // renders with no fallback to default.

    @Test fun `geometry field set to nan throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.geometry]
                left = nan
                width = 1.0
                height = 0.5
                lift = 0.0
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    @Test fun `geometry field set to inf throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.geometry]
                left = 0.0
                width = inf
                height = 0.5
                lift = 0.0
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    // --- notifier config ---

    @Test fun `notifier absent from layout config is null`() {
        val notifier = parseOrThrow("""
            [layouts.az.cells.r0c0]
            center = "a"
        """).layoutsByName["az"]!!.config.notifier
        assertNull(notifier)
    }

    @Test fun `global notifier position and timeout parsed from global config`() {
        val notifier = parseOrThrow("""
            [global.layouts_config.notifier]
            position = [0.0, 0.5, 1.0, 1.0]
            timeout = 3000
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.shift.cells.r0c0]
            center = "A"
        """).globalLayoutsConfig.notifier!!
        assertEquals(PositionType(0.0f, 0.5f, 1.0f, 1.0f), notifier.position)
        assertEquals(3000L, notifier.timeout)
    }

    @Test fun `per-layout notifier config is independent of global`() {
        val result = parseOrThrow("""
            [global.layouts_config.notifier]
            timeout = 3000
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.shift.config.notifier]
            timeout = 5000
            [layouts.shift.cells.r0c0]
            center = "A"
        """)
        assertEquals(3000L, result.globalLayoutsConfig.notifier!!.timeout)
        assertEquals(5000L, result.layoutsByName["shift"]!!.config.notifier!!.timeout)
    }

    @Test fun `notifier position wrong length throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.notifier]
                position = [0.0, 0.5, 1.0]
                [layouts.az.cells.r0c0]
                center = "a"
            """)
        }
    }

    // A NaN here passes both `< 0` and `> 1` (every NaN comparison is
    // false) and the start/end ordering checks too, so pre-fix it was
    // accepted outright.
    @Test fun `notifier position set to nan throws`() {
        assertFailsWith<IllegalArgumentException> {
            parseOrThrow("""
                [global.layouts_config.notifier]
                position = [0.0, 0.0, nan, 1.0]
                [layouts.az.cells.r0c0]
                center = "a"
            """.trimIndent())
        }
    }

}
