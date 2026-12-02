package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialGeometryType
import io.scottmckenzie.brick.config.PartialGridWeightsType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ConfigTomlConfigWhenTest {

    private val cells = """
        [layouts.az.cells.r0c0]
        center = "a"
        [layouts.az.cells.r0c1]
        center = "b"
    """.trimIndent()

    private fun parse(toml: String) = parseOrThrow(toml.trimIndent() + "\n" + cells)

    @Test fun `no config_when parses to no overrides`() {
        val result = parse("")
        assertTrue(result.globalLayoutsConfigWhen.isEmpty())
        assertTrue(result.layoutsByName.getValue("az").configWhen.isEmpty())
    }

    @Test fun `global overrides are parsed per orientation`() {
        val result = parse("""
            [global.layouts_config_when.orientation_landscape.geometry]
            height = 0.8
            [global.layouts_config_when.orientation_portrait]
            gesture_threshold = 30
        """)
        assertEquals(
            mapOf(
                OrientationType.LANDSCAPE to PartialLayoutConfigType(
                    geometry = PartialGeometryType(height = 0.8f),
                ),
                OrientationType.PORTRAIT to PartialLayoutConfigType(gestureThreshold = 30),
            ),
            result.globalLayoutsConfigWhen,
        )
    }

    @Test fun `layout overrides are parsed per orientation`() {
        val result = parse("""
            [layouts.az.config_when.orientation_landscape.theme]
            key_bg = "#112233ff"
            [layouts.az.config_when.orientation_landscape.grid_weights]
            cols = [0.3, 0.7]
        """)
        assertEquals(
            mapOf(
                OrientationType.LANDSCAPE to PartialLayoutConfigType(
                    theme = PartialLayoutThemeType(keyBg = ColorType(0x112233ffu)),
                    gridWeights = PartialGridWeightsType(colWeights = listOf(0.3f, 0.7f)),
                ),
            ),
            result.layoutsByName.getValue("az").configWhen,
        )
    }

    @Test fun `overrides are kept apart from the config they override`() {
        val result = parse("""
            [global.layouts_config]
            gesture_threshold = 20
            [global.layouts_config_when.orientation_landscape]
            gesture_threshold = 30
        """)
        assertEquals(20, result.globalLayoutsConfig.gestureThreshold)
        assertEquals(30, result.globalLayoutsConfigWhen.getValue(OrientationType.LANDSCAPE).gestureThreshold)
    }

    @Test fun `an unknown config_when key throws naming it`() {
        val e = assertFailsWith<IllegalArgumentException> {
            parse("""
                [layouts.az.config_when.upside_down]
                gesture_threshold = 30
            """)
        }
        assertTrue(e.message!!.contains("layouts.az.config_when.upside_down"), "message was: " + e.message)
    }

    // config rejects it; configtoml only reads it.
    @Test fun `global override grid_weights is read`() {
        val result = parse("""
            [global.layouts_config_when.orientation_landscape.grid_weights]
            cols = [0.3, 0.7]
        """)
        assertEquals(
            PartialGridWeightsType(colWeights = listOf(0.3f, 0.7f)),
            result.globalLayoutsConfigWhen.getValue(OrientationType.LANDSCAPE).gridWeights,
        )
    }

}
