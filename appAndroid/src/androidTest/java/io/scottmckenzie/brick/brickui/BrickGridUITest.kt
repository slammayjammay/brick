package io.scottmckenzie.brick.brickui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.brickcore.BrickCore
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickcore.NotifierType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigsAndroid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrickGridUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Which command and which buzz follow a press is decided outside the UI
    // (BrickCoreTest, BrickKeyboardVibrationTest). These check the press
    // messages the UI sends, and the popup it draws.
    companion object {
        val keyboardLayout: LayoutType by lazy {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val default = runBlocking { SavedConfigsAndroid.get(context).loadDefault() }
            parseAndResolveOrThrow((default as DefaultConfigTextResultType.Found).text)
                .layoutsByName["az"]!!
        }
    }

    private val up = listOf(DirectionType.Up)
    private val sent = mutableListOf<Triple<Int, Int, GestureEventType>>()
    // The pressed keys live in the core's state, so the popup only shows when
    // presses reach a core.
    private val core = BrickCore(configOf(keyboardLayout)).apply { switchLayout(keyboardLayout.name) }

    private fun configOf(layout: LayoutType) = ConfigType(layouts = listOf(layout), hostFieldRules = emptyList())

    // Loads a config holding only [layout] and switches to it.
    private fun BrickCore.show(layout: LayoutType) {
        load(configOf(layout))
        switchLayout(layout.name)
    }

    private fun setKeyboard() {
        composeTestRule.setContent {
            BrickGridUI(
                holder = core.state,
                onInput = { row, col, input ->
                    core.onInput(row, col, input)
                    sent += Triple(row, col, input)
                },
            )
        }
    }

    private fun sentBy(row: Int, col: Int) =
        sent.filter { it.first == row && it.second == col }.map { it.third }

    @Test fun tap_sendsStartedThenReleasedOnTheCenter() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput {
            down(center); up()
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Released(emptyList())), sentBy(1, 1))
    }

    @Test fun up_sendsThePathChangeAndReleasesOnIt() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput {
            down(center); moveTo(center + Offset(0f, -200f)); up()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            listOf(GestureEventType.Started, GestureEventType.PathChanged(up), GestureEventType.Released(up)),
            sentBy(1, 1),
        )
    }

    @Test fun holdingKey_showsOptions() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1")
            .performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertTextEquals("n")
        composeTestRule.onNodeWithTag("brick-cell-up").assertTextEquals("t")
    }

    @Test fun draggingUp_showsDepthOptions() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -200f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertTextEquals("t")
        composeTestRule.onNodeWithTag("brick-cell-down").assertTextEquals("d")
    }

    @Test fun draggingUpOnKeyWithoutUp_showsBlankCenter() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-0-0").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -200f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertTextEquals("")
    }

    @Test fun release_clearsOverlay() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput {
            down(center); up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertDoesNotExist()
    }

    // An interrupted touch commits nothing. cancel() here is not a test-only
    // shortcut: it sends the same platform cancel a device sends, and it
    // arrives looking like a finger lift, so the assertion is that the path
    // is null rather than the empty (centre) path a real lift would give.
    @Test fun cancel_clearsOverlayAndSendsCancelled() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1")
            .performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-key-1-1")
            .performTouchInput { cancel() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertDoesNotExist()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Cancelled), sentBy(1, 1))
    }

    // Started stands for the empty starting path, so no PathChanged follows
    // it (that would buzz twice).
    @Test fun touchDown_sendsOnlyStarted() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1")
            .performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started), sentBy(1, 1))
    }

    @Test fun directionChange_sendsPathChanged() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -200f))
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.PathChanged(up)), sentBy(1, 1))
    }

    // Backspace in the shipped az layout repeats while held.
    //
    // Matched by tag, not by text: the overlay is up between the down and
    // the up, and its centre slot shows the same label, so a text match
    // finds two nodes.
    @Test fun heldRepeat_sendsRepeatTicksThenOneRelease() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-2").performTouchInput { down(center) }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.onNodeWithTag("brick-key-1-2").performTouchInput { up() }
        composeTestRule.waitForIdle()
        val keySent = sentBy(1, 2)
        assertEquals(GestureEventType.Started, keySent.first())
        assertEquals(GestureEventType.Released(emptyList()), keySent.last())
        val ticks = keySent.drop(1).dropLast(1)
        assert(ticks.size > 1) { "Expected several repeat ticks: $keySent" }
        assert(ticks.all { it == GestureEventType.RepeatTick(emptyList()) }) { "Expected only ticks: $keySent" }
    }

    // A layout switch leaves a touch in flight alone: the key keeps sending
    // for it, and the core is the one that drops the press. The cell at this
    // grid position still exists in the new layout -- it is the same layout
    // under a new name -- so nothing here is torn down by the key vanishing.
    @Test fun layoutSwitchMidPress_keepsSendingAndHidesThePopup() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        core.show(keyboardLayout.copy(name = "other"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertDoesNotExist()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput { up() }
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Released(emptyList())), sentBy(1, 1))
    }

    // A state change mid-press, such as a notification appearing, leaves the
    // touch alone.
    @Test fun stateChangeMidPress_doesNotEndThePress() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-1").performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        core.setNotification(NotifierType(0, DisplayText.Plain("hi")))
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started), sentBy(1, 1))
    }

    // A key that leaves the screen mid-press still ends its press, once.
    @Test fun keyRemovedMidPress_sendsOneCancelled() {
        setKeyboard()
        composeTestRule.onNodeWithTag("brick-key-1-2").performTouchInput { down(center) }
        composeTestRule.waitForIdle()
        core.show(keyboardLayout.copy(cells = keyboardLayout.cells.take(1)))
        composeTestRule.waitForIdle()
        assertEquals(listOf(GestureEventType.Started, GestureEventType.Cancelled), sentBy(1, 2))
    }

    // --- drawing a given state, with no finger and no core ---

    private fun pixelNearCorner(tag: String): Int {
        val image = composeTestRule.onNodeWithTag(tag).captureToImage().toPixelMap()
        return image[8, 8].toArgb()
    }

    @Test fun pressedKeyInTheState_drawsPressedAndShowsThePopup() {
        val pressed = BrickStateType(activeLayout = keyboardLayout).let {
            it.copy(tracker = it.tracker.withPath(1, 1, emptyList(), it.gesturesAt(1, 1)))
        }
        composeTestRule.setContent {
            BrickGridUI(holder = MutableStateFlow(pressed), onInput = { _, _, _ -> })
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertTextEquals("n")
        assertNotEquals(pixelNearCorner("brick-key-1-0"), pixelNearCorner("brick-key-1-1"))
    }

    @Test fun tappingTheNotification_sendsItsIdAndPressesNoKey() {
        val tapped = mutableListOf<Long>()
        core.setNotification(NotifierType(7, DisplayText.Plain("hi")))
        composeTestRule.setContent {
            BrickGridUI(
                holder = core.state,
                onInput = { row, col, input -> sent += Triple(row, col, input) },
                onNotificationTap = { tapped += it },
            )
        }
        composeTestRule.onNodeWithTag("notifier").performTouchInput {
            down(center); up()
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(7L), tapped)
        assertEquals(emptyList<Triple<Int, Int, GestureEventType>>(), sent)
    }

    @Test fun pressedKeyInTheState_withTouchOff_drawsPressedAndShowsThePopup() {
        val pressed = BrickStateType(activeLayout = keyboardLayout).let {
            it.copy(tracker = it.tracker.withPath(1, 1, emptyList(), it.gesturesAt(1, 1)))
        }
        composeTestRule.setContent {
            BrickGridUI(holder = MutableStateFlow(pressed), onInput = null)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brick-cell-center").assertTextEquals("n")
        assertNotEquals(pixelNearCorner("brick-key-1-0"), pixelNearCorner("brick-key-1-1"))
    }

}
