package io.scottmckenzie.brick.configeditor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// The recorder cell must detect a Hold segment from a mid-swipe pause even
// though it has no bindings of its own -- production cells only
// arm the hold timer when a real binding needs it (GestureSetType.continuesIntoHold), so
// this exercises the debug-only path that always arms it. Its hold timing
// is fixed (300ms rest + 1500ms fill = 1800ms total) and independent of the
// layout's own hold config, since it's tied to the indicator animation
// rather than production behavior -- see GestureRecordDialogUI's constants.
//
// The prompt is reached through the editor: tap a cell, then "Add new
// action". Once it is open, autoAdvance is turned off so time only moves via
// explicit advanceTimeBy calls -- with it on, settling after a performTouchInput call fast-forwards
// the virtual clock to flush any still-pending delay() coroutine (including
// the real hold timer armed by an *earlier* performTouchInput call) before a
// later event like up() gets processed and cancels it, firing Hold early.
// The tradeoff: with autoAdvance off, nothing (not even waitForIdle()) turns
// an injected touch event into processed state on its own -- every touch()
// call below explicitly steps one frame afterward so Compose actually acts
// on what was just injected.
@RunWith(AndroidJUnit4::class)
class GestureRecordDialogUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setPrompt() {
        val toml = """
            [layouts.first.cells.r0c0]
            center = "a"
        """.trimIndent()
        val editor = (ConfigEditor.open(toml) as ConfigEditorOpenResultType.Opened).editor
        composeTestRule.setContent {
            ConfigEditorUI(editor = editor, onCopyToml = {}, onMessage = {})
        }
        composeTestRule.onNodeWithTag("brick-key-0-0").performClick()
        composeTestRule.onNodeWithTag("cellEditorAddGesture").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    // Continue closes the prompt and opens the action screen for the
    // recorded gesture, which shows its gesture key.
    private fun assertContinuedWith(gestureKey: String) {
        composeTestRule.onNodeWithTag("gestureInputPromptContinue").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("gestureInputPrompt").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cellActionEditorLabel").assertExists()
        composeTestRule.onNodeWithText(gestureKey).assertExists()
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        composeTestRule.onNodeWithTag("gestureInputPromptKeyboard").performTouchInput(block)
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun continueButton_disabledUntilGestureRecorded() {
        setPrompt()
        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("(none)")
        composeTestRule.onNodeWithTag("gestureInputPromptContinue").assertIsNotEnabled()
    }

    @Test
    fun quickSwipe_recordsPathWithoutHold() {
        setPrompt()
        touch {
            down(center)
            moveTo(center + Offset(0f, -300f))
            up()
        }

        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("up")
        composeTestRule.onNodeWithTag("gestureInputPromptContinue").assertIsEnabled()
    }

    @Test
    fun pauseMidSwipePastFullDuration_recordsHoldSegmentAndPassesItOnContinue() {
        setPrompt()
        touch {
            down(center)
            moveTo(center + Offset(0f, -300f))
        }
        composeTestRule.mainClock.advanceTimeBy(1900)
        touch { up() }

        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("up_hold")

        assertContinuedWith("up_hold")
    }

    @Test
    fun pauseShorterThanFullDuration_doesNotRecordHold() {
        setPrompt()
        touch {
            down(center)
            moveTo(center + Offset(0f, -300f))
        }
        composeTestRule.mainClock.advanceTimeBy(1000)
        touch { up() }

        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("up")
    }

    @Test
    fun movingBeforeHoldCompletes_restartsIndicatorWithoutRecordingHold() {
        setPrompt()
        touch {
            down(center)
            moveTo(center + Offset(0f, -300f))
        }
        composeTestRule.mainClock.advanceTimeBy(1000)
        touch {
            moveTo(center + Offset(300f, -300f))
            up()
        }

        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("up_right")
    }

    @Test
    fun gestureEnd_resetsIndicatorToIdle() {
        setPrompt()
        touch {
            down(center)
            moveTo(center + Offset(0f, -300f))
        }
        composeTestRule.mainClock.advanceTimeBy(1900)
        touch { up() }
        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("up_hold")

        // A brand-new gesture that ends quickly must not inherit the
        // previous gesture's completed hold state.
        touch {
            down(center)
            up()
        }
        composeTestRule.onNodeWithTag("gestureInputPromptText").assertTextEquals("center")
    }
}
