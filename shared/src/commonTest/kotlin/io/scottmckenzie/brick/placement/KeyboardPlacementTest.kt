package io.scottmckenzie.brick.placement

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeyboardPlacementTest {

    private val boxWidth = 400f
    private val boxHeight = 800f

    private data class Shape(val left: Float, val width: Float, val height: Float, val lift: Float)

    private fun placementFor(g: Shape) = KeyboardPlacement(
        left = g.left,
        width = g.width,
        height = g.height,
        lift = g.lift,
        boxWidthDp = boxWidth,
        boxHeightDp = boxHeight,
    )

    @Test fun `half-height keyboard is half the box tall`() {
        val placement = placementFor(Shape(left = 0f, width = 1f, height = 0.5f, lift = 0f))
        assertEquals(400f, placement.bodyHeightDp, 0.01f)
        assertEquals(400f, placement.containerHeightDp, 0.01f)
    }

    @Test fun `lift pushes the body up and grows the container`() {
        val placement = placementFor(Shape(left = 0f, width = 1f, height = 0.5f, lift = 0.2f))
        assertEquals(400f, placement.bodyHeightDp, 0.01f)
        // container = height + lift = 0.7
        assertEquals(560f, placement.containerHeightDp, 0.01f)
        assertEquals(160f, placement.liftDp, 0.01f)
    }

    @Test fun `body left and width are fractions of the box width`() {
        val placement = placementFor(Shape(left = 0.25f, width = 0.5f, height = 0.5f, lift = 0f))
        assertEquals(100f, placement.bodyLeftDp, 0.01f)
        assertEquals(200f, placement.bodyWidthDp, 0.01f)
    }

    @Test fun `container is exactly height plus lift tall`() {
        for (g in EVERY_SHAPE) {
            val height = placementFor(g).containerHeightDp
            assertEquals(boxHeight * (g.height + g.lift), height, 0.01f, "container height for $g")
        }
    }

    @Test fun `narrowing or shifting the keyboard leaves the container alone`() {
        val full = placementFor(Shape(left = 0f, width = 1f, height = 0.5f, lift = 0.1f))
        for (width in listOf(0.5f, 0.75f, 1f)) {
            for (left in listOf(0f, 0.1f, 1f - width)) {
                val placement = placementFor(
                    Shape(left = left, width = width, height = 0.5f, lift = 0.1f),
                )
                assertEquals(full.containerHeightDp, placement.containerHeightDp, 0.01f, "height at $left/$width")
            }
        }
    }

    // The lift band is the container below the body, so the body can never
    // reach past the container bottom.
    @Test fun `body always fits inside the container`() {
        for (g in EVERY_SHAPE) {
            val placement = placementFor(g)
            assertTrue(
                placement.bodyHeightDp <= placement.containerHeightDp + 0.01f,
                "body ${placement.bodyHeightDp} exceeds container ${placement.containerHeightDp} for $g",
            )
        }
    }

    private companion object {
        val EVERY_SHAPE = listOf(
            Shape(left = 0f, width = 1f, height = 0.5f, lift = 0f),
            Shape(left = 0f, width = 1f, height = 0.4f, lift = 0.1f),
            Shape(left = 0.25f, width = 0.5f, height = 0.3f, lift = 0.35f),
            Shape(left = 0.5f, width = 0.5f, height = 0.2f, lift = 0f),
            Shape(left = 0f, width = 1f, height = 0.9f, lift = 0f),
            Shape(left = 0f, width = 1f, height = 0.05f, lift = 0.85f),
        )
    }
}
