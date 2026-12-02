package io.scottmckenzie.brick.brickui.impl

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.config.resolvedLayout
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.GestureType
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrickKeyUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val centerAction = ImeCommandType.Insert("a")
    private val upAction = ImeCommandType.Insert("b")

    private val gestures = mapOf(
        emptyList<DirectionType>() to PartialKeybindingType("a", centerAction),
        listOf(DirectionType.Up) to PartialKeybindingType("b", upAction),
    )
    private val repeat200 = PartialRepeatType(delayMs = 200, rateMs = 50)
    private val gesturesCenterRepeat = mapOf(
        emptyList<DirectionType>() to PartialKeybindingType("a", centerAction, repeat200),
        listOf(DirectionType.Up) to PartialKeybindingType("b", upAction),
    )
    private val gesturesUpRepeat = mapOf(
        emptyList<DirectionType>() to PartialKeybindingType("a", centerAction),
        listOf(DirectionType.Up) to PartialKeybindingType("b", upAction, repeat200),
    )

    private val keyShown = mutableStateOf(true)

    // The key at (0, 0) of a one-key layout, reporting its press messages.
    private fun setKey(
        gestures: Map<GestureType, PartialKeybindingType> = this.gestures,
        thresholdDp: Int? = null,
        density: Float? = null,
        onInput: (GestureEventType) -> Unit,
    ) {
        val holder = MutableStateFlow(
            BrickStateType(
                activeLayout = resolvedLayout(
                    PartialLayoutType(
                        name = "test",
                        config = PartialLayoutConfigType(gestureThreshold = thresholdDp),
                        cells = listOf(listOf(PartialKeyCellType(gestures))),
                    ),
                ),
            ),
        )
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides if (density == null) LocalDensity.current else Density(density),
            ) {
                if (keyShown.value) {
                    BrickKeyUI(
                        holder = holder,
                        row = 0,
                        col = 0,
                        onInput = onInput,
                        modifier = Modifier.size(200.dp).testTag("key"),
                        theme = ConfigDefaults.THEME,
                    )
                }
            }
        }
    }

    private val centerPath = emptyList<DirectionType>()
    private val up = listOf(DirectionType.Up)

    @Test
    fun quickCenter_startsThenReleasesOnTheCenter() {
        val sent = mutableListOf<GestureEventType>()
        setKey(gestures = gesturesCenterRepeat, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center); up()
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Released(centerPath)), sent)
    }

    @Test
    fun holdPastDelay_sendsRepeatTicksThenOneRelease() {
        val sent = mutableListOf<GestureEventType>()
        setKey(gestures = gesturesCenterRepeat, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.onNodeWithTag("key").performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertEquals(GestureEventType.Started, sent.first())
        assertEquals(GestureEventType.Released(centerPath), sent.last())
        val middle = sent.drop(1).dropLast(1)
        assertTrue("expected multiple repeat ticks, got $sent", middle.size > 1)
        assertTrue("expected only repeat ticks, got $sent", middle.all { it == GestureEventType.RepeatTick(centerPath) })
    }

    @Test
    fun swipe_cancelsRepeat() {
        val sent = mutableListOf<GestureEventType>()
        setKey(gestures = gesturesCenterRepeat, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(50)
        composeTestRule.onNodeWithTag("key").performTouchInput {
            moveTo(center + Offset(0f, -300f))
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            listOf(GestureEventType.Started, GestureEventType.PathChanged(up), GestureEventType.Released(up)),
            sent,
        )
    }

    @Test
    fun swipeUpHoldPastDelay_sendsDirectionRepeatTicks() {
        val sent = mutableListOf<GestureEventType>()
        setKey(gestures = gesturesUpRepeat, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -300f))
        }
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.onNodeWithTag("key").performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.PathChanged(up)), sent.take(2))
        assertEquals(GestureEventType.Released(up), sent.last())
        val middle = sent.drop(2).dropLast(1)
        assertTrue("expected repeat ticks, got $sent", middle.size > 1)
        assertTrue("expected only repeat ticks, got $sent", middle.all { it == GestureEventType.RepeatTick(up) })
    }

    @Test
    fun swipeUpQuickRelease_releasesOnUp() {
        val sent = mutableListOf<GestureEventType>()
        setKey(gestures = gesturesUpRepeat, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -300f))
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            listOf(GestureEventType.Started, GestureEventType.PathChanged(up), GestureEventType.Released(up)),
            sent,
        )
    }

    // Touch positions arrive in pixels while the threshold is in dp. At
    // density 2.5 a 20dp threshold is 50px.
    private fun moveUpPx(px: Float): List<GestureEventType> {
        val sent = mutableListOf<GestureEventType>()
        setKey(thresholdDp = 20, density = 2.5f, onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -px))
            up()
        }
        composeTestRule.waitForIdle()
        return sent
    }

    @Test
    fun moveJustUnderThresholdInPixels_isStillCenter() {
        assertEquals(
            listOf(GestureEventType.Started, GestureEventType.Released(centerPath)),
            moveUpPx(49f),
        )
    }

    @Test
    fun moveJustOverThresholdInPixels_isUp() {
        assertEquals(
            listOf(GestureEventType.Started, GestureEventType.PathChanged(up), GestureEventType.Released(up)),
            moveUpPx(51f),
        )
    }

    @Test
    fun cancelledTouch_sendsCancelledWithNoRelease() {
        val sent = mutableListOf<GestureEventType>()
        setKey(onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            cancel()
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Cancelled), sent)
    }

    @Test
    fun keyLeavesCompositionMidPress_sendsCancelled() {
        val sent = mutableListOf<GestureEventType>()
        setKey(onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput { down(center) }
        composeTestRule.runOnIdle { keyShown.value = false }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Cancelled), sent)
    }

    @Test
    fun secondPressAfterFirst_startsFresh() {
        val sent = mutableListOf<GestureEventType>()
        setKey(onInput = { sent += it })
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center); up()
        }
        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -300f))
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            listOf(
                GestureEventType.Started, GestureEventType.Released(centerPath),
                GestureEventType.Started, GestureEventType.PathChanged(up), GestureEventType.Released(up),
            ),
            sent,
        )
    }
}
