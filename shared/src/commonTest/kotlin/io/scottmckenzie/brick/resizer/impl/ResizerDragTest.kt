package io.scottmckenzie.brick.resizer.impl

import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.resizer.impl.ResizerDrag.Edge
import kotlin.test.Test
import kotlin.test.assertEquals

class ResizerDragTest {

    // left .2, width .6, height .5, lift .2: right edge at .8, top at .7
    private val start = GeometryType(left = 0.2f, width = 0.6f, height = 0.5f, lift = 0.2f)

    private fun assertGeometry(expected: GeometryType, actual: GeometryType) {
        assertEquals(expected.left, actual.left, 0.0001f, "left")
        assertEquals(expected.width, actual.width, 0.0001f, "width")
        assertEquals(expected.height, actual.height, 0.0001f, "height")
        assertEquals(expected.lift, actual.lift, 0.0001f, "lift")
    }

    @Test fun `left edge moves only the left edge`() {
        val g = ResizerDrag.edges(start, setOf(Edge.LEFT), dx = -0.1f, dy = 0.3f)
        assertGeometry(start.copy(left = 0.1f, width = 0.7f), g)
    }

    @Test fun `left edge stops at the screen edge without moving the right edge`() {
        val g = ResizerDrag.edges(start, setOf(Edge.LEFT), dx = -0.5f, dy = 0f)
        assertGeometry(start.copy(left = 0f, width = 0.8f), g)
    }

    @Test fun `left edge stops at the minimum width`() {
        val g = ResizerDrag.edges(start, setOf(Edge.LEFT), dx = 0.9f, dy = 0f)
        assertGeometry(start.copy(left = 0.8f - GeometryRules.MIN_WIDTH, width = GeometryRules.MIN_WIDTH), g)
    }

    @Test fun `right edge stops at the screen edge without moving the left edge`() {
        val g = ResizerDrag.edges(start, setOf(Edge.RIGHT), dx = 0.5f, dy = 0f)
        assertGeometry(start.copy(width = 0.8f), g)
    }

    @Test fun `right edge stops at the minimum width`() {
        val g = ResizerDrag.edges(start, setOf(Edge.RIGHT), dx = -0.9f, dy = 0f)
        assertGeometry(start.copy(width = GeometryRules.MIN_WIDTH), g)
    }

    @Test fun `top edge stops at the cap without moving the bottom edge`() {
        val g = ResizerDrag.edges(start, setOf(Edge.TOP), dx = 0f, dy = -0.5f)
        assertGeometry(start.copy(height = GeometryRules.MAX_HEIGHT_PLUS_LIFT - 0.2f), g)
    }

    @Test fun `top edge stops at the minimum height`() {
        val g = ResizerDrag.edges(start, setOf(Edge.TOP), dx = 0f, dy = 0.9f)
        assertGeometry(start.copy(height = GeometryRules.MIN_HEIGHT), g)
    }

    @Test fun `bottom edge stops at the screen bottom without moving the top edge`() {
        val g = ResizerDrag.edges(start, setOf(Edge.BOTTOM), dx = 0f, dy = 0.5f)
        assertGeometry(start.copy(height = 0.7f, lift = 0f), g)
    }

    @Test fun `bottom edge stops at the minimum height`() {
        val g = ResizerDrag.edges(start, setOf(Edge.BOTTOM), dx = 0f, dy = -0.9f)
        assertGeometry(start.copy(height = GeometryRules.MIN_HEIGHT, lift = 0.7f - GeometryRules.MIN_HEIGHT), g)
    }

    @Test fun `corner keeps resizing one direction after the other hits its limit`() {
        val g = ResizerDrag.edges(start, setOf(Edge.TOP, Edge.RIGHT), dx = 0.5f, dy = -0.1f)
        assertGeometry(start.copy(width = 0.8f, height = 0.6f), g)
    }

    @Test fun `a keyboard under the minimum height does not crash and is raised to it`() {
        val short = GeometryType(left = 0.2f, width = 0.6f, height = 0.005f, lift = 0f)
        val g = ResizerDrag.edges(short, setOf(Edge.BOTTOM), dx = 0f, dy = -0.1f)
        assertGeometry(short.copy(height = GeometryRules.MIN_HEIGHT), g)
    }

    @Test fun `move keeps the size and stops at the screen edges`() {
        val g = ResizerDrag.move(start, dx = 0.5f, dy = -0.5f)
        assertGeometry(start.copy(left = 0.4f, lift = GeometryRules.MAX_HEIGHT_PLUS_LIFT - 0.5f), g)
    }

    @Test fun `a row border changes only the two rows next to it`() {
        val weights = GridWeightsType(rowWeights = listOf(0.25f, 0.25f, 0.5f), colWeights = listOf(0.5f, 0.5f))
        val w = ResizerDrag.borders(weights, row = 0, col = null, dx = 0.3f, dy = 0.1f)
        assertEquals(0.35f, w.rowWeights[0], 0.0001f)
        assertEquals(0.15f, w.rowWeights[1], 0.0001f)
        assertEquals(0.5f, w.rowWeights[2], 0.0001f)
        assertEquals(weights.colWeights, w.colWeights)
    }

    @Test fun `a border stops at the minimum weight instead of squishing other cells`() {
        val weights = GridWeightsType(rowWeights = listOf(0.25f, 0.25f, 0.5f), colWeights = listOf(0.5f, 0.5f))
        val w = ResizerDrag.borders(weights, row = 0, col = null, dx = 0f, dy = 0.9f)
        assertEquals(0.5f - GridWeightsRules.MIN_WEIGHT, w.rowWeights[0], 0.0001f)
        assertEquals(GridWeightsRules.MIN_WEIGHT, w.rowWeights[1], 0.0001f)
        assertEquals(0.5f, w.rowWeights[2], 0.0001f)
    }

    @Test fun `an intersection moves its row border and its column border`() {
        val weights = GridWeightsType(rowWeights = listOf(0.5f, 0.5f), colWeights = listOf(0.5f, 0.5f))
        val w = ResizerDrag.borders(weights, row = 0, col = 0, dx = -0.1f, dy = 0.2f)
        assertEquals(0.7f, w.rowWeights[0], 0.0001f)
        assertEquals(0.3f, w.rowWeights[1], 0.0001f)
        assertEquals(0.4f, w.colWeights[0], 0.0001f)
        assertEquals(0.6f, w.colWeights[1], 0.0001f)
    }
}
