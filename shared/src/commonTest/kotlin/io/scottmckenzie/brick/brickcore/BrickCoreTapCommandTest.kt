package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.GestureEventType
import kotlin.test.Test
import kotlin.test.assertEquals

// A tap on a key bound to each command string is answered with the command
// the string parses to. Was an on-device test that tapped a drawn key; the
// answer comes from the core, so it needs no device.
class BrickCoreTapCommandTest {

    private fun tap(command: String): KeyInputResultType {
        val core = BrickCore(ONE_KEY_CONFIG)
        core.load(
            parseAndResolveOrThrow("""
                [layouts.test.cells.r0c0]
                center = "$command"
            """),
        )
        // Loading picks no layout.
        core.switchLayout("test")
        core.onInput(0, 0, GestureEventType.Started)
        return core.onInput(0, 0, GestureEventType.Released(emptyList()))
    }

    private fun action(command: BrickCommandType) = KeyInputResultType.Action(command)

    @Test fun cursorMove_positiveX_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.CursorMove(3, 0)), tap("\$CursorMove:3"))
    }

    @Test fun cursorMove_negativeX_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.CursorMove(-3, 0)), tap("\$CursorMove:-3"))
    }

    @Test fun cursorMove_positiveY_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.CursorMove(0, 1)), tap("\$CursorMove:0:1"))
    }

    @Test fun cursorMove_negativeY_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.CursorMove(0, -1)), tap("\$CursorMove:0:-1"))
    }

    @Test fun cursorMove_bothParams_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.CursorMove(2, -1)), tap("\$CursorMove:2:-1"))
    }

    @Test fun selectAllText_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.SelectAllText), tap("\$SelectAllText"))
    }

    @Test fun copy_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.Copy), tap("\$Copy"))
    }

    @Test fun paste_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.Paste), tap("\$Paste"))
    }

    @Test fun undo_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.Undo), tap("\$Undo"))
    }

    @Test fun redo_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.Redo), tap("\$Redo"))
    }

    @Test fun undoLastInsert_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.UndoLastInsert), tap("\$UndoLastInsert"))
    }

    @Test fun dismissKeyboard_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.Dismiss), tap("\$Dismiss"))
    }

    @Test fun openApp_emitsCorrectCommand() {
        assertEquals(action(ImeCommandType.OpenApp), tap("\$OpenApp"))
    }
}
