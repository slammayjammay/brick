package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// Was an instrumented test, because BrickKeyboard built a real Android
// TextEditor internally and there was no way to give it another one.
// Nothing here is Android-specific: every assertion is on the resulting text.
class BrickKeyboardUndoLastInsertTest {

    private val editor = FakeTextEditor()
    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = editor,
        systemActions = SystemActionsFake(),
    )

    @Test fun undoLastInsert_removesExactlyTheLastInsertedText() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hello"))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("", editor.text)
    }

    @Test fun undoLastInsert_leavesPrecedingTextAlone() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("existing "))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("new"))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("existing ", editor.text)
    }

    @Test fun undoLastInsert_withNothingInserted_isNoOp() {
        // Committed straight to the editor, so BrickKeyboard never saw
        // an insert.
        editor.commitText("untouched")
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("untouched", editor.text)
    }

    @Test fun undoLastInsert_afterAnotherCommand_isNoOp() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hello"))
        keyboard.handleCommandOrSequence(ImeCommandType.Backspace)
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        // Backspace already removed the "o"; UndoLastInsert must not
        // remove anything more since Backspace reset the pending count.
        assertEquals("hell", editor.text)
    }

    // The key's own modifiers make this a key press, not an insert, even
    // with nothing armed.
    @Test fun undoLastInsert_afterAKeyOrInsertWithItsOwnModifiers_isNoOp() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hello"))
        keyboard.handleCommandOrSequence(ImeCommandType.KeyOrInsert(KeyType.Character('a'), KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft))))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("hello", editor.text)
    }

    @Test fun undoLastInsert_appliedTwice_onlyUndoesOnce() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hi"))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("", editor.text)
    }

    @Test fun undoLastInsert_afterAPressThatChoseNothing_isNoOp() {
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"
        """))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hello"))
        // A press let go on a path with no binding ends in Cancel; it must
        // invalidate the pending undo just like a real other-command would.
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(listOf(DirectionType.Up)))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("hello", editor.text)
    }

    // A layout switch inserts nothing and changes no text, so the insert
    // before it can still be undone. This is how a capital typed through a
    // one-shot layer is undone after the layer has returned.
    @Test fun undoLastInsert_afterALayoutSwitch_stillUndoes() {
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"

            [layouts.upper.cells.r0c0]
            center = "M"
        """))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("upper", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("M"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("upper", revertAfter = null))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("", editor.text)
    }

    @Test fun undoLastInsert_afterFieldSwitch_isNoOp() {
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("hello"))
        keyboard.startInput(ONE_KEY_CONFIG)
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("hello", editor.text)
    }
}
