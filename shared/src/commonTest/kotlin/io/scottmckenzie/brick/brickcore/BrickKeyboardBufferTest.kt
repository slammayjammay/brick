package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.EditTargetType
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import io.scottmckenzie.brick.textfield.TEST_TEXT_TRAITS
import io.scottmckenzie.brick.textfield.TextAndCursorsType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// The buffer and the target that text-editing commands act on: which commands
// follow the target, the switch rules, pull, commit, reset, and what the
// buffer survives.
class BrickKeyboardBufferTest {

    private val config = parseAndResolveOrThrow("""
        [config.on_host_field_detect]
        integer = { kind = "integer", commands = "${'$'}SwitchLayout:temp" }
        [layouts.main.cells.r0c0]
        center = "m"
        [layouts.temp.cells.r0c0]
        center = "t"
    """)

    private val host = FakeTextEditor(HOST_TEXT)
    private val keyboard = BrickKeyboard(
        config,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = host,
        systemActions = SystemActionsFake(),
    ).apply { startInput(config) }

    private val password = TEST_TEXT_TRAITS.copy(visibility = FieldVisibilityType.Hidden)
    private val none = FindCharFlags()

    private fun run(vararg commands: BrickCommandType) = commands.forEach(keyboard::handleCommandOrSequence)
    private fun buffer(): TextAndCursorsType = keyboard.buffer.text.let {
        TextAndCursorsType(it.text.toString(), 0, it.selection.start, it.selection.end)
    }
    private fun bufferText() = buffer().text

    private fun assertHostUntouched() {
        assertEquals(HOST_TEXT, host.text)
        assertEquals(emptyList(), host.calls)
    }

    // --- commands follow the target ---

    @Test fun `commands act on the host by default`() {
        run(ImeCommandType.Insert("!"))
        assertEquals("$HOST_TEXT!", host.text)
        assertEquals("", bufferText())
    }

    @Test fun `typing, keys, enter, tab and backspace act on the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(
            ImeCommandType.Insert("ab"),
            ImeCommandType.Key(KeyType.Character('c')),
            ImeCommandType.Enter,
            ImeCommandType.Tab,
            ImeCommandType.Backspace,
        )
        assertEquals("abc\n", bufferText())
        assertHostUntouched()
    }

    @Test fun `cursor and selection moves and select all act on the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abcd"), ImeCommandType.CursorMove(-1))
        assertEquals(3 to 3, buffer().anchor to buffer().active)
        run(ImeCommandType.SelectionMoveAnchor(-2, 0))
        assertEquals(1 to 3, buffer().anchor to buffer().active)
        run(ImeCommandType.SelectionMoveActive(1, 0))
        assertEquals(1 to 4, buffer().anchor to buffer().active)
        run(ImeCommandType.SelectAllText)
        assertEquals(0 to 4, buffer().anchor to buffer().active)
        assertHostUntouched()
    }

    @Test fun `copy and paste act on the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("ab"), ImeCommandType.SelectAllText, ImeCommandType.Copy, ImeCommandType.CursorMove(1))
        run(ImeCommandType.Paste)
        assertEquals("abab", bufferText())
        assertHostUntouched()
    }

    @Test fun `undo, redo and undo last insert act on the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("ab"), ImeCommandType.Undo)
        assertEquals("", bufferText())
        run(ImeCommandType.Redo)
        assertEquals("ab", bufferText())
        run(ImeCommandType.Insert("cd"), ImeCommandType.UndoLastInsert)
        assertEquals("ab", bufferText())
        assertHostUntouched()
    }

    @Test fun `findChar acts on the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("hello"), ImeCommandType.CursorMove(-5))
        run(FindCharCommandType.FindCharNext('l', none))
        assertEquals(3, buffer().active)
        run(FindCharCommandType.FindCharEnterNext(none), ImeCommandType.Insert("o"))
        assertEquals("hello", bufferText())
        assertEquals(5, buffer().active)
        assertHostUntouched()
    }

    // --- switching ---

    @Test fun `toggling swaps the target`() {
        run(ImeCommandType.SetTarget(null))
        run(ImeCommandType.Insert("b"))
        run(ImeCommandType.SetTarget(null))
        run(ImeCommandType.Insert("h"))
        assertEquals("b", bufferText())
        assertEquals("${HOST_TEXT}h", host.text)
    }

    @Test fun `switching target drops the pending undo last insert`() {
        run(ImeCommandType.Insert("x"))
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        run(ImeCommandType.UndoLastInsert)
        assertEquals("${HOST_TEXT}x", host.text)
    }

    @Test fun `switching target cancels a waiting findChar`() {
        run(FindCharCommandType.FindCharEnterNext(none))
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("o"))
        assertEquals("o", bufferText())
    }

    @Test fun `setting the current target does nothing`() {
        host.setSelection(0, 0)
        run(ImeCommandType.Insert("x"))
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        run(ImeCommandType.UndoLastInsert)
        assertEquals(HOST_TEXT, host.text)

        run(FindCharCommandType.FindCharEnterNext(none))
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        run(ImeCommandType.Insert("o"))
        assertEquals(HOST_TEXT, host.text)
        assertEquals(5, host.selection.second)
    }

    @Test fun `findChar's last search survives a switch`() {
        host.setSelection(0, 0)
        run(FindCharCommandType.FindCharNext('o', none))
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("xo"), ImeCommandType.CursorMove(-2))
        run(FindCharCommandType.FindCharReplay)
        assertEquals(2, buffer().active)
    }

    @Test fun `switching target leaves armed modifiers alone`() {
        run(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.SetTarget(null))
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.state.value.armedModifiers)
    }

    // --- focus ---

    @Test fun `the buffer is unfocused by default`() {
        assertFalse(keyboard.buffer.focused)
    }

    @Test fun `setting the target sets focus`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        assertTrue(keyboard.buffer.focused)
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        assertFalse(keyboard.buffer.focused)
    }

    @Test fun `toggling the target toggles focus`() {
        run(ImeCommandType.SetTarget(null))
        assertTrue(keyboard.buffer.focused)
        run(ImeCommandType.SetTarget(null))
        assertFalse(keyboard.buffer.focused)
    }

    @Test fun `reset keeps focus`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.BufferReset)
        assertTrue(keyboard.buffer.focused)
    }

    @Test fun `close unfocuses the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        keyboard.close()
        assertFalse(keyboard.buffer.focused)
    }

    // --- pull ---

    @Test fun `pull copies the host's text and selection into the buffer, whatever the target`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        host.setSelection(0, 5)
        run(ImeCommandType.BufferPull)
        assertEquals(TextAndCursorsType(HOST_TEXT, 0, 0, 5), buffer())
    }

    @Test fun `pull is undone like any other buffer edit`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        run(ImeCommandType.BufferPull)
        run(ImeCommandType.Undo)
        assertEquals("draft", bufferText())
    }

    @Test fun `pull is refused on a password field without reading it`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        host.traits = password
        run(ImeCommandType.BufferPull)
        assertEquals("draft", bufferText())
        assertEquals(0, host.reads)
    }

    @Test fun `a failed pull leaves the buffer unchanged`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        host.readThrows = true
        run(ImeCommandType.BufferPull)
        assertEquals("draft", bufferText())
    }

    @Test fun `pull drops the pending undo last insert`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("x"))
        run(ImeCommandType.BufferPull)
        run(ImeCommandType.UndoLastInsert)
        assertEquals(HOST_TEXT, bufferText())
    }

    // --- commit ---

    @Test fun `commit inserts the buffer's text at the host's cursor, whatever the target`() {
        host.setSelection(5, 5)
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("new"))
        run(ImeCommandType.BufferCommit)
        assertEquals("hellonew world", host.text)
        assertEquals(8 to 8, host.selection)
        assertEquals("new", bufferText())
    }

    @Test fun `commit gives the host the buffer's cursor within the inserted text`() {
        host.setSelection(5, 5)
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("new"), ImeCommandType.CursorMove(-1))
        run(ImeCommandType.BufferCommit)
        assertEquals("hellonew world", host.text)
        assertEquals(7 to 7, host.selection)
    }

    @Test fun `commit gives the host the buffer's selection, keeping its direction`() {
        host.setSelection(5, 5)
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("new"), ImeCommandType.SelectionMoveActive(-2, 0))
        run(ImeCommandType.BufferCommit)
        assertEquals("hellonew world", host.text)
        assertEquals(8 to 6, host.selection)
    }

    @Test fun `commit over the host's whole field leaves the host matching the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("bye"), ImeCommandType.CursorMove(-2))
        run(ImeCommandType.SetTarget(EditTargetType.Host), ImeCommandType.SelectAllText)
        run(ImeCommandType.BufferCommit)
        assertEquals("bye", host.text)
        assertEquals(1 to 1, host.selection)
    }

    @Test fun `commit replaces the host's selection`() {
        host.setSelection(0, 5)
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("bye"))
        run(ImeCommandType.BufferCommit)
        assertEquals("bye world", host.text)
        assertEquals(3 to 3, host.selection)
    }

    @Test fun `commit writes a password field without reading it`() {
        host.traits = password
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("new"), ImeCommandType.CursorMove(-1))
        run(ImeCommandType.BufferCommit)
        assertEquals("${HOST_TEXT}new", host.text)
        assertEquals(0, host.reads)
    }

    @Test fun `committing an empty buffer deletes the host's selection`() {
        host.setSelection(0, 6)
        run(ImeCommandType.BufferCommit)
        assertEquals("world", host.text)
    }

    @Test fun `committing an empty buffer at a cursor leaves the host's text alone`() {
        run(ImeCommandType.BufferCommit)
        assertEquals(HOST_TEXT, host.text)
    }

    @Test fun `commit drops the pending undo last insert`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abc"))
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        run(ImeCommandType.Insert("x"))
        run(ImeCommandType.BufferCommit)
        run(ImeCommandType.UndoLastInsert)
        assertEquals("${HOST_TEXT}xabc", host.text)
    }

    // --- reset ---

    @Test fun `reset empties the buffer and its undo history`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        run(ImeCommandType.BufferReset)
        assertEquals("", bufferText())
        run(ImeCommandType.Undo)
        assertEquals("", bufferText())
    }

    // --- what the buffer survives ---

    @Test fun `field detection reads the host while the buffer is the target`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        host.traits = TEST_TEXT_TRAITS.copy(kind = FieldKindType.Integer)
        keyboard.startInput(config)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a one-shot layout counts insertions into the buffer`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.SwitchLayout("temp", revertAfter = 1), ImeCommandType.Insert("x"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `the buffer and target survive a field focus, a config load and a layout switch`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        keyboard.onStop()
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"
            [layouts.other.cells.r0c0]
            center = "o"
        """))
        run(ImeCommandType.SwitchLayout("other", revertAfter = null), ImeCommandType.Insert("!"))
        assertEquals("draft!", bufferText())
        assertHostUntouched()
    }

    @Test fun `close empties the buffer and sets the target to the host`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("draft"))
        keyboard.close()
        run(ImeCommandType.Insert("!"))
        assertEquals("$HOST_TEXT!", host.text)
        assertEquals("", bufferText())
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Undo)
        assertEquals("", bufferText())
    }

    // --- what pull, commit and reset leave alone ---

    @Test fun `pull, commit and reset leave armed modifiers and a waiting findChar alone`() {
        host.setSelection(0, 0)
        run(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft), FindCharCommandType.FindCharEnterNext(none))
        run(ImeCommandType.BufferReset)
        run(ImeCommandType.BufferCommit)
        run(ImeCommandType.BufferPull)
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.state.value.armedModifiers)
        run(ImeCommandType.Insert("o"))
        assertEquals(HOST_TEXT, host.text)
        assertEquals(5, host.selection.second)
    }

    // --- which end a buffer view touch moves ---

    private fun selectAllInBuffer() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abcd"), ImeCommandType.SelectAllText)
    }

    @Test fun `switch post swaps which end a touch moves, and back`() {
        selectAllInBuffer()
        run(ImeCommandType.BufferSelectionSwitchPost)
        assertTrue(keyboard.buffer.movesAnchor)
        run(ImeCommandType.BufferSelectionSwitchPost)
        assertFalse(keyboard.buffer.movesAnchor)
    }

    @Test fun `switch post does nothing without a selection`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abcd"))
        run(ImeCommandType.BufferSelectionSwitchPost)
        assertFalse(keyboard.buffer.movesAnchor)
    }

    @Test fun `switch post acts on the buffer whatever the target`() {
        selectAllInBuffer()
        run(ImeCommandType.SetTarget(EditTargetType.Host))
        run(ImeCommandType.BufferSelectionSwitchPost)
        assertTrue(keyboard.buffer.movesAnchor)
        assertHostUntouched()
    }

    @Test fun `selection commands ignore switch post`() {
        selectAllInBuffer()
        run(ImeCommandType.BufferSelectionSwitchPost)
        run(ImeCommandType.SelectionMoveActive(-1, 0))
        assertEquals(0 to 3, buffer().anchor to buffer().active)
        run(ImeCommandType.SelectionMoveAnchor(1, 0))
        assertEquals(1 to 3, buffer().anchor to buffer().active)
    }

    @Test fun `a command that collapses the selection turns switch post off`() {
        selectAllInBuffer()
        run(ImeCommandType.BufferSelectionSwitchPost)
        run(ImeCommandType.Insert("x"), ImeCommandType.SelectAllText)
        assertFalse(keyboard.buffer.movesAnchor)
    }

    @Test fun `a touch that collapses the selection turns switch post off`() {
        selectAllInBuffer()
        run(ImeCommandType.BufferSelectionSwitchPost)
        keyboard.moveBufferSelection(2, 2)
        assertFalse(keyboard.buffer.movesAnchor)
    }

    // --- buffer view touches ---

    @Test fun `a touch moves the buffer's selection`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abcd"))
        keyboard.moveBufferSelection(1, 3)
        assertEquals(1 to 3, buffer().anchor to buffer().active)
        assertHostUntouched()
    }

    @Test fun `a touch drops the pending undo last insert when the buffer is the target`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("abcd"))
        keyboard.moveBufferSelection(2, 2)
        run(ImeCommandType.UndoLastInsert)
        assertEquals("abcd", bufferText())
    }

    @Test fun `a touch leaves the host's pending undo last insert when the host is the target`() {
        run(ImeCommandType.Insert("x"))
        keyboard.moveBufferSelection(0, 0)
        run(ImeCommandType.UndoLastInsert)
        assertEquals(HOST_TEXT, host.text)
    }

    @Test fun `a touch leaves armed modifiers armed`() {
        run(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.moveBufferSelection(0, 0)
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.state.value.armedModifiers)
    }

    @Test fun `a touch leaves a waiting findChar waiting`() {
        run(ImeCommandType.SetTarget(EditTargetType.Buffer))
        run(ImeCommandType.Insert("hello"), ImeCommandType.CursorMove(-5))
        run(FindCharCommandType.FindCharEnterNext(none))
        keyboard.moveBufferSelection(0, 0)
        run(ImeCommandType.Insert("l"))
        assertEquals("hello", bufferText())
        assertEquals(3, buffer().active)
    }

    @Test fun `reset, close and pull turn switch post off`() {
        for (end in listOf({ run(ImeCommandType.BufferReset) }, { keyboard.close() }, { run(ImeCommandType.BufferPull) })) {
            selectAllInBuffer()
            run(ImeCommandType.BufferSelectionSwitchPost)
            end()
            assertFalse(keyboard.buffer.movesAnchor)
        }
    }

    @Test fun `a waiting findChar does not take switch post`() {
        selectAllInBuffer()
        run(FindCharCommandType.FindCharEnterNext(none))
        run(ImeCommandType.BufferSelectionSwitchPost)
        assertTrue(keyboard.buffer.movesAnchor)
        run(ImeCommandType.Insert("b"))
        assertEquals("abcd", bufferText())
    }

    // --- from config ---

    @Test fun `key sequences in config reach the buffer`() {
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = { label = "edit", command = ["${'$'}BufferReset", "${'$'}SetTarget:buffer"] }
            [layouts.main.cells.r0c1]
            center = { label = "done", command = ["${'$'}BufferCommit", "${'$'}SetTarget"] }
        """))
        tap(0, 0)
        run(ImeCommandType.Insert("!"))
        tap(0, 1)
        run(ImeCommandType.Insert("?"))
        assertEquals("$HOST_TEXT!?", host.text)
        assertEquals("!", bufferText())
    }

    private fun tap(row: Int, col: Int) {
        keyboard.onInput(row, col, GestureEventType.Started)
        keyboard.onInput(row, col, GestureEventType.Released(emptyList()))
    }

    private companion object {
        const val HOST_TEXT = "hello world"
    }
}
