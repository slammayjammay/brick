package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// findChar's integration with BrickKeyboard's command dispatch: the
// armed intercept, sequences, the armed modifiers and undo-last-insert record
// it must leave alone, the one-shot layout countdown it advances, the
// lifetime hooks, haptics, and which command names which character. The find
// math itself is covered by TextNavigationTest / FindCharTest.
class BrickKeyboardFindCharTest {

    private val editor = FakeTextEditor("hello world")
    private val systemActions = SystemActionsFake()
    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = editor,
        systemActions = systemActions,
    )

    private val none = FindCharFlags()
    private fun cursor(at: Int) = editor.setSelection(at, at)
    private fun anchor() = editor.getTextAndCursors().anchor

    // --- armed intercept ---

    @Test fun `an armed find consumes the next dispatched command`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("hello world", editor.text) // "o" was not typed
        assertEquals(5, anchor())               // the find ran instead
    }

    @Test fun `a command an armed find consumes is not reported as run`() {
        val ran = mutableListOf<BrickCommandType>()
        val reporting = BrickKeyboard(
            ONE_KEY_CONFIG,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = editor,
            systemActions = systemActions,
            onCommandRan = { ran += it },
        )
        cursor(0)
        reporting.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        reporting.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals(listOf<BrickCommandType>(FindCharCommandType.FindCharEnterNext(none)), ran)
    }

    @Test fun `FindCharEnterPrev arms a backward find`() {
        cursor(11)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterPrev(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("hello world", editor.text) // "o" was not typed
        assertEquals(8, anchor())               // "hello wo|rld"
    }

    @Test fun `FindCharEnterPrev uses its flags`() {
        cursor(11)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterPrev(FindCharFlags(anyCase = true)))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("W"))
        assertEquals(7, anchor()) // "hello w|orld"
    }

    @Test fun `FindCharReplay repeats a FindCharPrev backward`() {
        cursor(11)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharPrev('o', none))
        assertEquals(8, anchor())
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharReplay)
        assertEquals(5, anchor()) // "hello| world"
    }

    @Test fun `a non-target command after an arm is swallowed`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Backspace)
        assertEquals("hello world", editor.text) // nothing deleted
        assertEquals(0, anchor())               // and no find
    }

    @Test fun `only the first member of a sequence is consumed`() {
        cursor(0)
        keyboard.handleCommandOrSequence(BrickCommandSequenceType(listOf(
            FindCharCommandType.FindCharEnterNext(none),
            ImeCommandType.Insert("o"), // consumed as the target, not typed
            ImeCommandType.Insert("!"), // runs normally, at the find landing
        )))
        assertEquals("hello! world", editor.text)
    }

    @Test fun `Dismiss is never swallowed by an armed findChar`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Dismiss)
        assertContains(systemActions.calls, "dismiss") // keyboard closed
    }

    @Test fun `Dismiss closes the keyboard even mid-sequence after an arm`() {
        cursor(0)
        keyboard.handleCommandOrSequence(BrickCommandSequenceType(listOf(
            FindCharCommandType.FindCharEnterNext(none),
            ImeCommandType.Dismiss,
        )))
        assertContains(systemActions.calls, "dismiss")
    }

    @Test fun `a text command is taken by an armed findChar and not run`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Copy)
        assertEquals(emptyList(), editor.calls)
    }

    @Test fun `a keyboard command runs normally and keeps the arm`() {
        for (command in listOf(ImeCommandType.ShowImeSwitcher, ImeCommandType.OpenApp)) {
            val editor = FakeTextEditor("hello world")
            val systemActions = SystemActionsFake()
            val keyboard = BrickKeyboard(
                ONE_KEY_CONFIG,
                CoroutineScope(Dispatchers.Unconfined),
                textEditor = editor,
                systemActions = systemActions,
            )
            editor.setSelection(0, 0)
            keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
            keyboard.handleCommandOrSequence(command)
            assertEquals(1, systemActions.calls.size, "ran $command")
            keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
            assertEquals(5, editor.getTextAndCursors().anchor, "found after $command")
        }
    }

    // --- layout switches while armed ---

    private val twoLayouts = parseAndResolveOrThrow("""
        [layouts.main.cells.r0c0]
        center = "m"

        [layouts.temp.cells.r0c0]
        center = "t"
    """)

    @Test fun `a layout switch runs normally and keeps the arm`() {
        keyboard.startInput(twoLayouts)
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = null))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("hello world", editor.text)
        assertEquals(5, anchor())
    }

    @Test fun `a character taken by findChar advances the one-shot layout countdown`() {
        keyboard.startInput(twoLayouts)
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals(5, anchor())
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a command that cancels the arm does not advance the countdown`() {
        keyboard.startInput(twoLayouts)
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.Backspace)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    // --- armed modifiers and undo-last-insert record findChar must not touch ---

    @Test fun `an armed modifier survives a findChar and applies to the next key`() {
        cursor(5)
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharPrev('h', none))
        keyboard.handleCommandOrSequence(ImeCommandType.Key(KeyType.Character('a')))
        assertContains(editor.calls, "sendKey(a, [ShiftLeft])")
    }

    @Test fun `an armed modifier survives the keystroke a find consumes`() {
        cursor(0)
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o")) // consumed as the target
        assertEquals(5, anchor())                        // the find ran
        keyboard.handleCommandOrSequence(ImeCommandType.Key(KeyType.Character('a')))
        assertContains(editor.calls, "sendKey(a, [ShiftLeft])")
    }

    @Test fun `findChar does not reset the pending undo-last-insert`() {
        editor.setSelection(11, 11)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("XYZ"))
        val afterInsert = editor.text.length
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharPrev('h', none)) // moves the cursor
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertTrue(editor.text.length < afterInsert) // the record survived: undo still deleted
    }

    @Test fun `a CursorMove by contrast does reset the pending undo-last-insert`() {
        editor.setSelection(11, 11)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("XYZ"))
        val afterInsert = editor.text.length
        keyboard.handleCommandOrSequence(ImeCommandType.CursorMove(-3))
        keyboard.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals(afterInsert, editor.text.length) // undo was a no-op
    }

    // --- the character a command names ---

    // Arms a forward find at the start of [text], then dispatches [command].
    private fun armedThen(text: String, command: BrickCommandType): FakeTextEditor {
        val editor = FakeTextEditor(text)
        val keyboard = BrickKeyboard(
            ONE_KEY_CONFIG,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = editor,
            systemActions = SystemActionsFake(),
        )
        editor.setSelection(0, 0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.handleCommandOrSequence(command)
        // The arm is gone either way, so this is typed where the find left the
        // cursor.
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("!"))
        return editor
    }

    @Test fun `a command naming one character supplies the target`() {
        for (supply in listOf(
            ImeCommandType.Insert("o"),
            ImeCommandType.KeyOrInsert(KeyType.Character('o')),
            ImeCommandType.Key(KeyType.Character('o')),
        )) {
            assertEquals("hello! world", armedThen("hello world", supply).text, "supplied by $supply")
        }
    }

    @Test fun `a space or a non-ASCII character is a target`() {
        for ((supply, result) in listOf(
            ImeCommandType.Insert(" ") to "a !bé",
            ImeCommandType.Key(KeyType.Named(NamedKeyType.Space)) to "a !bé",
            ImeCommandType.Insert("é") to "a bé!",
        )) {
            assertEquals(result, armedThen("a bé", supply).text, "supplied by $supply")
        }
    }

    @Test fun `tab and enter name a tab and a newline`() {
        for (supply in listOf(ImeCommandType.Tab, ImeCommandType.Key(KeyType.Named(NamedKeyType.Tab)))) {
            assertEquals("a\t!b\nc", armedThen("a\tb\nc", supply).text, "supplied by $supply")
        }
        assertEquals("a\tb\n!c", armedThen("a\tb\nc", ImeCommandType.Enter).text)
    }

    @Test fun `a command not naming exactly one character is swallowed`() {
        for (swallowed in listOf<BrickCommandType>(
            ImeCommandType.Insert("😀"), // two code units, not one character
            ImeCommandType.Insert(""),
            ImeCommandType.Insert("ja"),
            ImeCommandType.Key(KeyType.Modifier(ModifierKeyType.ShiftLeft)),
            ImeCommandType.Key(KeyType.Named(NamedKeyType.ArrowLeft)),
            ImeCommandType.Copy,
            FindCharCommandType.FindCharEnterPrev(none), // does not re-arm
        )) {
            assertEquals("!a😀 b", armedThen("a😀 b", swallowed).text, "after $swallowed")
        }
    }

    // --- lifetime hooks ---

    @Test fun `onStartInput clears the arm so the next command runs normally`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.startInput(ONE_KEY_CONFIG)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("ohello world", editor.text) // "o" typed -- arm was gone
    }

    @Test fun `a press that ends in Cancel clears the arm`() {
        // The key has no Up binding, so a press let go on Up chooses nothing.
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"
        """))
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(none))
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(listOf(DirectionType.Up)))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("o"))
        assertEquals("ohello world", editor.text)
    }

    @Test fun `onStop clears the replay record`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharNext('o', none)) // records replay
        keyboard.onStop()
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharReplay)
        assertEquals(0, anchor()) // nothing to replay
    }

    @Test fun `onStartInput keeps the replay record`() {
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharNext('o', none))
        keyboard.startInput(ONE_KEY_CONFIG)
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharReplay)
        assertEquals(5, anchor()) // replayed
    }

    // --- notification on read failure ---

    @Test fun `a read failure notifies with the shared message`() {
        cursor(3)
        editor.readThrows = true
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharNext('o', none))
        editor.readThrows = false
        assertEquals(DisplayText.Resource("keyboard_notice_read_failed"), keyboard.state.value.notification?.message)
        assertEquals(3, anchor())
    }

    // --- haptics ---

    // The per-gesture pulse comes from a key press (onInput), not from
    // running a command, so findChar run through handleCommandOrSequence
    // buzzes nothing, hit or miss. The rule check runs first so a layout with an action_choose
    // vibration is open; otherwise this would pass for the wrong reason.
    @Test fun `findChar run as a command does not buzz, hit or miss`() {
        val keyboard = BrickKeyboard(
            ONE_KEY_CONFIG,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = editor,
            systemActions = systemActions,
        ).apply {
            startInput(parseAndResolveOrThrow("""
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}SwitchLayout:main" }
                [layouts.main.config.vibrate]
                action_choose = "KeyboardTap"
                [layouts.main.cells.r0c0]
                center = "m"
            """))
        }
        val listener = FakeVibrationListener(keyboard)
        assertEquals("main", keyboard.state.value.activeLayout.name)
        cursor(0)
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharNext('o', none)) // hit
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharNext('z', none)) // miss
        assertEquals(5, anchor())
        assertEquals(emptyList(), listener.played)
    }
}
