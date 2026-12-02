package io.scottmckenzie.brick.resizer.impl

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.GeometryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Confirms the resizer's drag wiring actually moves/resizes the geometry
 * (the gestures are otherwise untested). The starting geometry leaves
 * room to shrink width, grow height, and lift without hitting a
 * `GeometryRules.clamp` floor/ceiling.
 */
@RunWith(AndroidJUnit4::class)
class ResizerHandlesUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // left .2, width .6, height .5, lift .2  (height+lift = .7 of screen)
    private val start =
        GeometryType(left = 0.2f, width = 0.6f, height = 0.5f, lift = 0.2f)

    private fun resizerHandlesUI(
        keyboardGeometry: androidx.compose.runtime.MutableState<GeometryType>,
        rowCount: Int = 3,
        colCount: Int = 3,
    ) {
        composeTestRule.setContent {
            BoxWithConstraints {
                ResizerHandlesUI(
                    keyboardGeometry = keyboardGeometry.value,
                    screenHeightDp = maxHeight.value,
                    gridWeights = ConfigDefaults.gridWeights(rowCount, colCount),
                    rowCount = rowCount,
                    colCount = colCount,
                    onGeometryChange = { keyboardGeometry.value = it },
                    onWeightsChange = {},
                )
            }
        }
    }

    @Test fun draggingRightHandleInward_narrowsTheKeyboard() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry)
        composeTestRule.onNodeWithTag("resize-handle-right").performTouchInput {
            down(center); moveBy(Offset(-200f, 0f)); up()
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "width should shrink from ${start.width}, got ${keyboardGeometry.value.width}",
            keyboardGeometry.value.width < start.width,
        )
    }

    @Test fun draggingTopHandleUp_growsTheKeyboardTaller() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry)
        composeTestRule.onNodeWithTag("resize-handle-top").performTouchInput {
            down(center); moveBy(Offset(0f, -150f)); up()
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "height should grow from ${start.height}, got ${keyboardGeometry.value.height}",
            keyboardGeometry.value.height > start.height,
        )
    }

    @Test fun draggingBottomHandleDown_growsTheKeyboardTaller() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry)
        composeTestRule.onNodeWithTag("resize-handle-bottom").performTouchInput {
            down(center); moveBy(Offset(0f, 150f)); up()
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "height should grow from ${start.height}, got ${keyboardGeometry.value.height}",
            keyboardGeometry.value.height > start.height,
        )
    }

    @Test fun draggingBodyUpAndRight_movesAndLiftsTheKeyboard() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry, rowCount = 1, colCount = 1)
        composeTestRule.onNodeWithTag("resize-move").performTouchInput {
            down(center); moveBy(Offset(100f, -80f)); up()
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "left should move right from ${start.left}, got ${keyboardGeometry.value.left}",
            keyboardGeometry.value.left > start.left,
        )
        assertTrue(
            "lift should grow from ${start.lift}, got ${keyboardGeometry.value.lift}",
            keyboardGeometry.value.lift > start.lift,
        )
    }

    @Test fun draggingDoesNotEscapeTheScreen() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry, rowCount = 1, colCount = 1)
        // A big move toward the top-right must stay on-screen.
        composeTestRule.onNodeWithTag("resize-move").performTouchInput {
            down(center); moveBy(Offset(4000f, -4000f)); up()
        }
        composeTestRule.waitForIdle()
        assertTrue(keyboardGeometry.value.left in 0f..(1f - keyboardGeometry.value.width) + 0.001f)
        assertTrue(keyboardGeometry.value.lift in 0f..(1f - keyboardGeometry.value.height) + 0.001f)
    }

    @Test fun draggingBottomHandleFarUp_stopsAtTheMinimumHeightWithoutMovingTheTop() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry)
        composeTestRule.onNodeWithTag("resize-handle-bottom").performTouchInput {
            down(center); moveBy(Offset(0f, -4000f)); up()
        }
        composeTestRule.waitForIdle()
        val g = keyboardGeometry.value
        assertEquals(GeometryRules.MIN_HEIGHT, g.height, 0.001f)
        assertEquals(start.lift + start.height, g.lift + g.height, 0.001f)
    }

    @Test fun draggingLeftHandleFarLeft_doesNotMoveTheRightEdge() {
        val keyboardGeometry = mutableStateOf(start)
        resizerHandlesUI(keyboardGeometry)
        composeTestRule.onNodeWithTag("resize-handle-left").performTouchInput {
            down(center); moveBy(Offset(-4000f, 0f)); up()
        }
        composeTestRule.waitForIdle()
        val g = keyboardGeometry.value
        assertEquals(0f, g.left, 0.001f)
        assertEquals(start.left + start.width, g.left + g.width, 0.001f)
    }

    /**
     * Regression: the inner divider's pixels-to-weight scale has to follow
     * the keyboard's current height, not the height it had when the resizer
     * was first composed. Drag a row divider down, halve the keyboard height
     * (as an outer-edge drag would), then drag the same pixel distance back
     * up -- on a half-height keyboard those pixels are worth twice as much
     * weight, so the second drag must overshoot the starting weights rather
     * than cancel the first exactly.
     */
    @Test fun innerRowDragScaleFollowsTheCurrentKeyboardHeight() {
        val keyboardGeometry = mutableStateOf(start)
        val gridWeights = mutableStateOf(ConfigDefaults.gridWeights(3, 3))
        composeTestRule.setContent {
            BoxWithConstraints {
                ResizerHandlesUI(
                    keyboardGeometry = keyboardGeometry.value,
                    screenHeightDp = maxHeight.value,
                    gridWeights = gridWeights.value,
                    rowCount = 3,
                    colCount = 3,
                    onGeometryChange = { keyboardGeometry.value = it },
                    onWeightsChange = { gridWeights.value = it },
                )
            }
        }
        val startRow0 = gridWeights.value.rowWeights[0]

        composeTestRule.onNodeWithTag("resize-row-0").performTouchInput {
            down(center); moveBy(Offset(0f, 100f)); up()
        }
        composeTestRule.waitForIdle()
        val grown = gridWeights.value.rowWeights[0]
        assertTrue(
            "row 0 should grow from $startRow0, got $grown",
            grown > startRow0,
        )

        composeTestRule.runOnUiThread {
            keyboardGeometry.value =
                keyboardGeometry.value.copy(height = start.height / 2)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("resize-row-0").performTouchInput {
            down(center); moveBy(Offset(0f, -100f)); up()
        }
        composeTestRule.waitForIdle()
        val shrunk = gridWeights.value.rowWeights[0]
        assertTrue(
            "the same drag should count for more on a half-height keyboard: " +
                "started $startRow0, grew to $grown, ended $shrunk",
            shrunk < startRow0 - (grown - startRow0) * 0.5f,
        )
    }
}
