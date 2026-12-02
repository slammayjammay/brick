package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GeometryRulesTest {

    @Test fun `default is full width, default height, docked`() {
        val d = ConfigDefaults.GEOMETRY
        assertEquals(0f, d.left, 0.001f)
        assertEquals(1f, d.width, 0.001f)
        assertEquals(0.5f, d.height, 0.001f)
        assertEquals(0f, d.lift, 0.001f)
    }

    @Test fun `default is unchanged by clamp`() {
        assertEquals(
            ConfigDefaults.GEOMETRY,
            GeometryRules.clamp(ConfigDefaults.GEOMETRY),
        )
    }

    @Test fun `width clamps up to the minimum width fraction`() {
        val c = GeometryRules.clamp(GeometryType(left = 0f, width = 0.005f, height = 0.6f, lift = 0f))
        assertEquals(GeometryRules.MIN_WIDTH, c.width, 0.001f)
    }

    @Test fun `height clamps up to the minimum height fraction`() {
        val c = GeometryRules.clamp(GeometryType(left = 0f, width = 1f, height = 0.005f, lift = 0f))
        assertEquals(GeometryRules.MIN_HEIGHT, c.height, 0.0001f)
    }

    @Test fun `left pins inside the screen when pushed past the right edge`() {
        val c = GeometryRules.clamp(GeometryType(left = 0.9f, width = 0.5f, height = 0.6f, lift = 0f))
        assertEquals(0.5f, c.left, 0.001f)  // width 0.5 -> left <= 0.5
    }

    @Test fun `lift pins so height plus lift never exceeds the cap`() {
        val c = GeometryRules.clamp(GeometryType(left = 0f, width = 1f, height = 0.6f, lift = 0.9f))
        assertEquals(0.3f, c.lift, 0.001f)  // height 0.6 -> lift <= 0.9 - 0.6
    }

    @Test fun `height pins at the cap`() {
        val c = GeometryRules.clamp(GeometryType(left = 0f, width = 1f, height = 1f, lift = 0f))
        assertEquals(GeometryRules.MAX_HEIGHT_PLUS_LIFT, c.height, 0.001f)
    }

    @Test fun `negative offsets pin to zero`() {
        val c = GeometryRules.clamp(GeometryType(left = -0.2f, width = 0.6f, height = 0.6f, lift = -0.2f))
        assertEquals(0f, c.left, 0.001f)
        assertEquals(0f, c.lift, 0.001f)
    }

    @Test fun `NaN components fall back to the default and then clamp`() {
        val c = GeometryRules.clamp(GeometryType(
            left = Float.NaN,
            width = Float.NaN,
            height = Float.NaN,
            lift = Float.NaN,
        ))
        assertEquals(ConfigDefaults.GEOMETRY, c)
    }

    @Test fun `infinite components fall back to the default and then clamp`() {
        val c = GeometryRules.clamp(GeometryType(
            left = Float.POSITIVE_INFINITY,
            width = Float.NEGATIVE_INFINITY,
            height = Float.POSITIVE_INFINITY,
            lift = Float.NEGATIVE_INFINITY,
        ))
        assertEquals(ConfigDefaults.GEOMETRY, c)
    }

    @Test fun `a single NaN component does not poison the finite ones`() {
        val c = GeometryRules.clamp(GeometryType(left = 0.1f, width = 0.6f, height = Float.NaN, lift = 0.2f))
        assertEquals(0.1f, c.left, 0.001f)
        assertEquals(0.6f, c.width, 0.001f)
        assertEquals(ConfigDefaults.GEOMETRY.height, c.height, 0.001f)
        assertEquals(0.2f, c.lift, 0.001f)
    }

    @Test fun `width floor also re-pins left when near the right edge`() {
        val c = GeometryRules.clamp(GeometryType(left = 1f, width = 0.005f, height = 0.6f, lift = 0f))
        // width 0.005 -> floor to 0.01; then left must be <= 0.99
        assertEquals(0.01f, c.width, 0.0001f)
        assertEquals(0.99f, c.left, 0.0001f)
    }

    @Test fun `values inside their bounds are allowed`() {
        assertNull(GeometryRules.problem(PartialGeometryType(left = 0f, width = 0.01f, height = 0.9f, lift = 0f)))
    }

    @Test fun `a width under the minimum is not allowed`() {
        assertEquals(
            DisplayText.Resource("config_geometry_width", listOf(0.01f)),
            GeometryRules.problem(PartialGeometryType(width = 0.005f)),
        )
    }

    @Test fun `a height under the minimum is not allowed`() {
        assertEquals(
            DisplayText.Resource("config_geometry_height", listOf(0.01f, 0.9f)),
            GeometryRules.problem(PartialGeometryType(height = 0.005f)),
        )
    }

    @Test fun `a lift over the cap is not allowed`() {
        assertEquals(
            DisplayText.Resource("config_geometry_lift", listOf(0.9f)),
            GeometryRules.problem(PartialGeometryType(lift = 0.95f)),
        )
    }

    @Test fun `left plus width over 1 does not fit`() {
        assertEquals(
            DisplayText.Resource("config_geometry_left_width"),
            GeometryRules.problem(GeometryType(left = 0.5f, width = 0.6f, height = 0.5f, lift = 0f)),
        )
    }

    @Test fun `height plus lift over the cap does not fit`() {
        assertEquals(
            DisplayText.Resource("config_geometry_height_lift", listOf(0.9f)),
            GeometryRules.problem(GeometryType(left = 0f, width = 1f, height = 0.6f, lift = 0.4f)),
        )
    }
}
