package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.configtoml.parseOrThrow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

class ConfigDefaultsTest {

    private val global: PartialLayoutConfigType by lazy {
        val toml = SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString()
        parseOrThrow(toml).globalLayoutsConfig
    }

    @Test fun `display mode matches the shipped config`() {
        assertEquals(ConfigDefaults.DISPLAY_MODE, global.displayMode)
    }

    @Test fun `gesture threshold matches the shipped config`() {
        assertEquals(ConfigDefaults.GESTURE_THRESHOLD_DP, global.gestureThreshold)
    }

    @Test fun `hold delay matches the shipped config`() {
        assertEquals(ConfigDefaults.HOLD_DELAY_MS, global.hold?.delay)
    }

    @Test fun `repeat matches the shipped config`() {
        assertEquals(ConfigDefaults.REPEAT.delayMs, global.repeat?.delayMs)
        assertEquals(ConfigDefaults.REPEAT.rateMs, global.repeat?.rateMs)
    }

    @Test fun `geometry matches the shipped config`() {
        val geometry = ConfigDefaults.GEOMETRY
        assertEquals(
            PartialGeometryType(geometry.left, geometry.width, geometry.height, geometry.lift),
            global.geometry,
        )
    }

    @Test fun `notifier matches the shipped config`() {
        assertEquals(
            PartialLayoutNotifierType(ConfigDefaults.NOTIFIER.position, ConfigDefaults.NOTIFIER.timeout),
            global.notifier,
        )
    }

    @Test fun `overlay matches the shipped config`() {
        assertEquals(PartialLayoutOverlayType(ConfigDefaults.OVERLAY.position), global.overlay)
    }

    @Test fun `theme matches the shipped config`() {
        val theme = ConfigDefaults.THEME
        assertEquals(
            PartialLayoutThemeType(
                containerBg = theme.containerBg,
                keyboardBorder = theme.keyboardBorder,
                keyBg = theme.keyBg,
                keyFg = theme.keyFg,
                keyPressedBg = theme.keyPressedBg,
                keyPressedFg = theme.keyPressedFg,
                overlayBg = theme.overlayBg,
                overlayFg = theme.overlayFg,
                notifierBg = theme.notifierBg,
                notifierFg = theme.notifierFg,
                bufferCursor = theme.bufferCursor,
                bufferGoalpost = theme.bufferGoalpost,
                bufferGoalpostEnds = theme.bufferGoalpostEnds,
                bufferHighlight = theme.bufferHighlight,
                bufferUnfocusedScrim = theme.bufferUnfocusedScrim,
            ),
            global.theme,
        )
    }
}
