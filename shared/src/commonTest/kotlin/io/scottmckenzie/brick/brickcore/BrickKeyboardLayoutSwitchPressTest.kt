package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// A press held across a switch to a different layout is dropped without the
// side effects of a cancel.
class BrickKeyboardLayoutSwitchPressTest {

    private val config = parseAndResolveOrThrow("""
        [layouts.main.config.vibrate]
        action_start = "GestureThresholdActivate"
        action_cancel = "Reject"

        [layouts.main.cells.r0c0]
        center = "m"

        [layouts.other.config.vibrate]
        action_start = "GestureThresholdActivate"
        action_cancel = "Reject"

        [layouts.other.cells.r0c0]
        center = "o"
    """)
    private val editor = FakeTextEditor("hello world")
    private val keyboard = BrickKeyboard(
        config,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = editor,
        systemActions = SystemActionsFake(),
    )
    private val listener = FakeVibrationListener(keyboard)

    private val start = VibrationType.GestureThresholdActivate

    // Starts a press on (0, 0) in main, then switches to other.
    private fun pressThenSwitch() {
        keyboard.switchLayout("main")
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.switchLayout("other")
    }

    @Test fun `the dropped press does not buzz again`() {
        pressThenSwitch()
        keyboard.onInput(0, 0, GestureEventType.PathChanged(listOf(DirectionType.Up)))
        keyboard.onInput(0, 0, GestureEventType.Released(listOf(DirectionType.Up)))
        assertEquals(listOf(start), listener.played)
    }

    @Test fun `letting go of the dropped press types nothing`() {
        pressThenSwitch()
        keyboard.onInput(0, 0, GestureEventType.Released(emptyList()))
        assertEquals("hello world", editor.text)
    }

    @Test fun `armed modifiers stay armed`() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        pressThenSwitch()
        keyboard.onInput(0, 0, GestureEventType.Cancelled)
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.state.value.armedModifiers)
    }

    @Test fun `the pending undo-last-insert is kept`() {
        editor.setSelection(11, 11)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("XYZ"))
        pressThenSwitch()
        keyboard.onInput(0, 0, GestureEventType.Cancelled)
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("hello world", editor.text)
    }

    @Test fun `an armed find stays armed`() {
        editor.setSelection(0, 0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(FindCharFlags()))
        pressThenSwitch()
        keyboard.onInput(0, 0, GestureEventType.Cancelled)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("hello world", editor.text)
        assertEquals(5, editor.getTextAndCursors().anchor)
    }
}
