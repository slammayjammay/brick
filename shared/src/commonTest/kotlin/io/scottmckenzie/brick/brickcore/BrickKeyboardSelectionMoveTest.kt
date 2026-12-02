package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// The selection moves' integration with BrickKeyboard's command
// dispatch: the armed modifiers and undo-last-insert record they use up, and
// the read failure notice. The moves themselves are covered by
// SelectionMoverTest.
class BrickKeyboardSelectionMoveTest {

    private val editor = FakeTextEditor("hello world")
    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = editor,
        systemActions = SystemActionsFake(),
    )

    @Test fun `SelectionMoveActive runs through dispatch`() {
        editor.setSelection(2, 2)
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveActive(3))
        assertEquals(2 to 5, editor.selection)
    }

    @Test fun `SelectionMoveAnchor runs through dispatch`() {
        editor.setSelection(2, 5)
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveAnchor(-2))
        assertEquals(0 to 5, editor.selection)
    }

    @Test fun `a selection move uses up armed modifiers`() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveActive(-1))
        assertEquals(emptySet(), keyboard.state.value.armedModifiers)
    }

    @Test fun `a selection move resets the pending undo-last-insert`() {
        editor.setSelection(11, 11)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("XYZ"))
        val afterInsert = editor.text.length
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveActive(-3))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals(afterInsert, editor.text.length)
    }

    @Test fun `a read failure notifies with the shared message`() {
        editor.setSelection(3, 3)
        editor.readThrows = true
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveActive(1))
        editor.readThrows = false
        assertEquals(DisplayText.Resource("keyboard_notice_read_failed"), keyboard.state.value.notification?.message)
        assertEquals(3 to 3, editor.selection)
    }

    @Test fun `a successful move shows no notice`() {
        editor.setSelection(3, 3)
        keyboard.handleCommandOrSequence(ImeCommandType.SelectionMoveActive(1))
        assertNull(keyboard.state.value.notification?.message)
    }
}
