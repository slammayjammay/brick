package io.scottmckenzie.brick.textfield

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class InMemoryTextEditorTest {

    private fun editor(text: String = "", cursor: Int = text.length) =
        InMemoryTextEditor(TextFieldState(text, TextRange(cursor)), FieldTraitsType.Plain)

    private val InMemoryTextEditor.text get() = state.text.toString()
    private val InMemoryTextEditor.cursor get() = state.selection.start

    @Test fun `commitText inserts at the cursor and returns the length`() {
        val e = editor("ac", cursor = 1)
        assertEquals(1, e.commitText("b"))
        assertEquals("abc", e.text)
        assertEquals(2, e.cursor)
    }

    @Test fun `commitText replaces the selection`() {
        val e = editor("hello world")
        e.setSelection(0, 5)
        e.commitText("bye")
        assertEquals("bye world", e.text)
    }

    @Test fun `commitText counts UTF-16 units`() {
        assertEquals(2, editor().commitText("\uD83D\uDE00"))
    }

    @Test fun `deleteLastInsert removes that many units before the cursor`() {
        val e = editor("hello")
        e.deleteLastInsert(3)
        assertEquals("he", e.text)
    }

    @Test fun `deleteLastInsert past the start stops at the start`() {
        val e = editor("hi")
        e.deleteLastInsert(10)
        assertEquals("", e.text)
    }

    @Test fun `backspace removes one char`() {
        val e = editor("abc")
        e.backspace()
        assertEquals("ab", e.text)
    }

    @Test fun `backspace removes a whole surrogate pair`() {
        val e = editor("a\uD83D\uDE00")
        e.backspace()
        assertEquals("a", e.text)
    }

    @Test fun `backspace removes a whole combining sequence`() {
        val e = editor("ae\u0301")
        e.backspace()
        assertEquals("a", e.text)
    }

    @Test fun `backspace removes a whole flag`() {
        val e = editor("a\uD83C\uDDFA\uD83C\uDDF8")
        e.backspace()
        assertEquals("a", e.text)
    }

    @Test fun `backspace at the start does nothing`() {
        val e = editor("abc", cursor = 0)
        e.backspace()
        assertEquals("abc", e.text)
    }

    @Test fun `backspace removes the selection`() {
        val e = editor("hello")
        e.setSelection(1, 4)
        e.backspace()
        assertEquals("ho", e.text)
        assertEquals(1, e.cursor)
    }

    @Test fun `enter and tab insert their characters`() {
        val e = editor("a")
        e.enter()
        e.tab()
        assertEquals("a\n\t", e.text)
    }

    @Test fun `moveCursor moves horizontally and clamps`() {
        val e = editor("abc", cursor = 1)
        e.moveCursor(1, 0)
        assertEquals(2, e.cursor)
        e.moveCursor(-10, 0)
        assertEquals(0, e.cursor)
        e.moveCursor(10, 0)
        assertEquals(3, e.cursor)
    }

    @Test fun `moveCursor moves by whole grapheme clusters`() {
        val e = editor("a\uD83D\uDE00e\u0301b", cursor = 0)
        e.moveCursor(1, 0)
        assertEquals(1, e.cursor)
        e.moveCursor(1, 0)
        assertEquals(3, e.cursor)
        e.moveCursor(1, 0)
        assertEquals(5, e.cursor)
        e.moveCursor(-2, 0)
        assertEquals(1, e.cursor)
    }

    @Test fun `moveCursor down keeps the column`() {
        val e = editor("abcd\nefgh", cursor = 2)
        e.moveCursor(0, 1)
        assertEquals(7, e.cursor)
    }

    @Test fun `moveCursor down onto a shorter line lands on its end`() {
        val e = editor("abcd\nef", cursor = 3)
        e.moveCursor(0, 1)
        assertEquals(7, e.cursor)
    }

    @Test fun `moveCursor up keeps the column`() {
        val e = editor("abcd\nefgh", cursor = 7)
        e.moveCursor(0, -1)
        assertEquals(2, e.cursor)
    }

    @Test fun `moveCursor up from the first line goes to the start`() {
        val e = editor("abcd", cursor = 3)
        e.moveCursor(0, -1)
        assertEquals(0, e.cursor)
    }

    @Test fun `moveCursor down from the last line goes to the end`() {
        val e = editor("abcd", cursor = 1)
        e.moveCursor(0, 1)
        assertEquals(4, e.cursor)
    }

    @Test fun `Home and End go to the line edges`() {
        val e = editor("ab\ncd", cursor = 4)
        e.sendKey(KeyType.Named(NamedKeyType.Home), emptySet())
        assertEquals(3, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.End), emptySet())
        assertEquals(5, e.cursor)
    }

    @Test fun `unbound keys do nothing`() {
        val e = editor("abc", cursor = 1)
        e.sendKey(KeyType.Named(NamedKeyType.Escape), emptySet())
        e.sendKey(KeyType.Character('a'), setOf(ModifierKeyType.ControlLeft, ModifierKeyType.AltLeft))
        e.sendKey(KeyType.Character('q'), setOf(ModifierKeyType.ControlLeft))
        assertEquals("abc", e.text)
        assertEquals(TextRange(1), e.state.selection)
    }

    private val ctrl = setOf(ModifierKeyType.ControlLeft)
    private val shift = setOf(ModifierKeyType.ShiftRight)
    private val ctrlShift = ctrl + shift

    @Test fun `a plain key types its character`() {
        val e = editor("ac", cursor = 1)
        e.sendKey(KeyType.Character('b'), emptySet())
        assertEquals("abc", e.text)
        assertEquals(2, e.cursor)
    }

    @Test fun `Shift with a letter types it in uppercase`() {
        val e = editor()
        e.sendKey(KeyType.Character('a'), shift)
        assertEquals("A", e.text)
    }

    @Test fun `Shift with a digit or symbol types its shifted character`() {
        val e = editor()
        e.sendKey(KeyType.Character('1'), shift)
        e.sendKey(KeyType.Character(';'), shift)
        e.sendKey(KeyType.Character('\\'), shift)
        assertEquals("!:|", e.text)
    }

    @Test fun `a typed key replaces the selection`() {
        val e = editor("hello")
        e.setSelection(0, 5)
        e.sendKey(KeyType.Character('x'), emptySet())
        assertEquals("x", e.text)
    }

    @Test fun `Space types a space with or without Shift`() {
        val e = editor()
        e.sendKey(KeyType.Named(NamedKeyType.Space), emptySet())
        e.sendKey(KeyType.Character(' '), shift)
        assertEquals("  ", e.text)
    }

    @Test fun `Ctrl A selects all`() {
        val e = editor("abc", cursor = 1)
        e.sendKey(KeyType.Character('a'), ctrl)
        assertEquals(TextRange(0, 3), e.state.selection)
    }

    @Test fun `Ctrl C and Ctrl V copy and paste`() {
        val e = editor("hello")
        e.setSelection(0, 2)
        e.sendKey(KeyType.Character('c'), ctrl)
        e.setSelection(5, 5)
        e.sendKey(KeyType.Character('v'), ctrl)
        assertEquals("hellohe", e.text)
    }

    @Test fun `Ctrl X cuts the selection`() {
        val e = editor("hello")
        e.setSelection(0, 2)
        e.sendKey(KeyType.Character('x'), ctrl)
        assertEquals("llo", e.text)
        e.sendKey(KeyType.Character('v'), ctrl)
        assertEquals("hello", e.text)
    }

    @Test fun `cut with no selection changes nothing`() {
        val e = editor("hello", cursor = 2)
        e.cut()
        assertEquals("hello", e.text)
    }

    @Test fun `Ctrl Z undoes and Ctrl Y and Ctrl Shift Z redo`() {
        val e = editor()
        e.commitText("a")
        e.sendKey(KeyType.Character('z'), ctrl)
        assertEquals("", e.text)
        e.sendKey(KeyType.Character('y'), ctrl)
        assertEquals("a", e.text)
        e.sendKey(KeyType.Character('z'), ctrl)
        e.sendKey(KeyType.Character('z'), ctrlShift)
        assertEquals("a", e.text)
    }

    @Test fun `plain Backspace Delete Enter and Tab act on the text`() {
        val e = editor("abc", cursor = 1)
        e.sendKey(KeyType.Named(NamedKeyType.Delete), emptySet())
        assertEquals("ac", e.text)
        e.sendKey(KeyType.Named(NamedKeyType.Backspace), emptySet())
        assertEquals("c", e.text)
        e.sendKey(KeyType.Named(NamedKeyType.Enter), emptySet())
        e.sendKey(KeyType.Named(NamedKeyType.Tab), emptySet())
        assertEquals("\n\tc", e.text)
    }

    @Test fun `delete removes the whole grapheme cluster after the cursor`() {
        val e = editor("a\uD83D\uDE00b", cursor = 1)
        e.delete()
        assertEquals("ab", e.text)
    }

    @Test fun `delete at the end of the text does nothing`() {
        val e = editor("ab")
        e.delete()
        assertEquals("ab", e.text)
    }

    @Test fun `delete removes only the selection when there is one`() {
        val e = editor("abcd")
        e.setSelection(1, 3)
        e.delete()
        assertEquals("ad", e.text)
    }

    @Test fun `backspaceWord removes the word behind the cursor`() {
        val e = editor("one two  three", cursor = 8)
        e.backspaceWord()
        assertEquals("one  three", e.text)
        assertEquals(4, e.cursor)
    }

    @Test fun `backspaceWord crosses line breaks`() {
        val e = editor("one\ntwo", cursor = 4)
        e.backspaceWord()
        assertEquals("two", e.text)
    }

    @Test fun `backspaceWord with a selection removes only the selection`() {
        val e = editor("one two")
        e.setSelection(2, 5)
        e.backspaceWord()
        assertEquals("onwo", e.text)
    }

    @Test fun `backspaceWord at the start does nothing`() {
        val e = editor("one", cursor = 0)
        e.backspaceWord()
        assertEquals("one", e.text)
    }

    @Test fun `deleteWord removes up to the end of the word`() {
        val e = editor("one two three", cursor = 3)
        e.deleteWord()
        assertEquals("one three", e.text)
        assertEquals(3, e.cursor)
    }

    @Test fun `deleteWord from inside a word removes the rest of it`() {
        val e = editor("hello world", cursor = 2)
        e.deleteWord()
        assertEquals("he world", e.text)
    }

    @Test fun `deleteWord with a selection removes only the selection`() {
        val e = editor("one two")
        e.setSelection(1, 5)
        e.deleteWord()
        assertEquals("owo", e.text)
    }

    @Test fun `Ctrl Backspace and Ctrl Delete delete by word`() {
        val e = editor("one two three", cursor = 7)
        e.sendKey(KeyType.Named(NamedKeyType.Backspace), ctrl)
        assertEquals("one  three", e.text)
        e.sendKey(KeyType.Named(NamedKeyType.Delete), ctrl)
        assertEquals("one ", e.text)
    }

    @Test fun `navigateWordPrev goes to the start of the previous word`() {
        val e = editor("one two", cursor = 7)
        e.navigateWordPrev()
        assertEquals(4, e.cursor)
        e.navigateWordPrev()
        assertEquals(0, e.cursor)
        e.navigateWordPrev()
        assertEquals(0, e.cursor)
    }

    @Test fun `navigateWordNext goes to the end of the next word`() {
        val e = editor("one two", cursor = 0)
        e.navigateWordNext()
        assertEquals(3, e.cursor)
        e.navigateWordNext()
        assertEquals(7, e.cursor)
        e.navigateWordNext()
        assertEquals(7, e.cursor)
    }

    @Test fun `words are runs of non-whitespace by default`() {
        val e = editor("foo.bar(baz) x", cursor = 0)
        e.navigateWordNext()
        assertEquals(12, e.cursor)
    }

    @Test fun `the word rule can be changed`() {
        val e = InMemoryTextEditor(
            TextFieldState("foo.bar", TextRange(0)),
            FieldTraitsType.Plain,
            isWordChar = { it.isLetterOrDigit() },
        )
        e.navigateWordNext()
        assertEquals(3, e.cursor)
        e.navigateWordNext()
        assertEquals(7, e.cursor)
    }

    @Test fun `select extends the selection from the anchor`() {
        val e = editor("one two three", cursor = 4)
        e.navigateWordNext(select = true)
        assertEquals(TextRange(4, 7), e.state.selection)
        e.navigateWordNext(select = true)
        assertEquals(TextRange(4, 13), e.state.selection)
        e.navigateWordPrev(select = true)
        assertEquals(TextRange(4, 8), e.state.selection)
    }

    @Test fun `select can pass back over the anchor`() {
        val e = editor("abcdef", cursor = 3)
        e.moveCursor(-5, 0, select = true)
        assertEquals(TextRange(3, 0), e.state.selection)
    }

    @Test fun `Ctrl Left and Ctrl Right move by word`() {
        val e = editor("one two", cursor = 0)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowRight), ctrl)
        assertEquals(3, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowLeft), ctrl)
        assertEquals(0, e.cursor)
    }

    @Test fun `Ctrl Shift Right selects by word`() {
        val e = editor("one two", cursor = 0)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowRight), ctrlShift)
        assertEquals(TextRange(0, 3), e.state.selection)
    }

    @Test fun `navigateDocStart and navigateDocEnd go to the text edges`() {
        val e = editor("ab\ncd", cursor = 4)
        e.navigateDocStart()
        assertEquals(0, e.cursor)
        e.navigateDocEnd()
        assertEquals(5, e.cursor)
    }

    @Test fun `Ctrl Up and Ctrl Down move to the blank lines around`() {
        val e = editor("a\nb\n\nc\nd", cursor = 0)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowDown), ctrl)
        assertEquals(4, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowDown), ctrl)
        assertEquals(8, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowUp), ctrl)
        assertEquals(4, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowUp), ctrl)
        assertEquals(0, e.cursor)
    }

    @Test fun `Ctrl Shift Down selects to the blank line`() {
        val e = editor("a\n\nb", cursor = 0)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowDown), ctrlShift)
        assertEquals(TextRange(0, 2), e.state.selection)
    }

    @Test fun `Ctrl Shift Backspace deletes by word`() {
        val e = editor("one two", cursor = 7)
        e.sendKey(KeyType.Named(NamedKeyType.Backspace), ctrlShift)
        assertEquals("one ", e.text)
    }

    private fun pagedEditor(lines: Int, rows: Int?, cursor: Int = 0): InMemoryTextEditor {
        val viewport = TextViewport().also { it.rows = rows }
        val text = (0 until lines).joinToString("\n") { "l$it" }
        return InMemoryTextEditor(TextFieldState(text, TextRange(cursor)), FieldTraitsType.Plain, viewport = viewport)
    }

    @Test fun `page down moves by the viewport rows less one`() {
        val e = pagedEditor(lines = 20, rows = 5)
        e.navigatePageDown()
        assertEquals(12, e.cursor)
        e.navigatePageUp()
        assertEquals(0, e.cursor)
    }

    @Test fun `page moves keep the column`() {
        val e = pagedEditor(lines = 20, rows = 5, cursor = 1)
        e.navigatePageDown()
        assertEquals(13, e.cursor)
    }

    @Test fun `page moves stop at the text edges`() {
        val e = pagedEditor(lines = 3, rows = 10)
        e.navigatePageDown()
        assertEquals(e.text.length, e.cursor)
        e.navigatePageUp()
        assertEquals(0, e.cursor)
    }

    @Test fun `a one row viewport pages by one line`() {
        val e = pagedEditor(lines = 5, rows = 1)
        e.navigatePageDown()
        assertEquals(3, e.cursor)
    }

    @Test fun `page moves do nothing without a measured viewport`() {
        val e = pagedEditor(lines = 20, rows = null, cursor = 4)
        e.navigatePageDown()
        assertEquals(4, e.cursor)
        e.navigatePageUp()
        assertEquals(4, e.cursor)
    }

    @Test fun `page keys move the cursor and Shift selects`() {
        val e = pagedEditor(lines = 20, rows = 5)
        e.sendKey(KeyType.Named(NamedKeyType.PageDown), emptySet())
        assertEquals(12, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.PageUp), shift)
        assertEquals(TextRange(12, 0), e.state.selection)
    }

    @Test fun `Ctrl Home and Ctrl End go to the text edges`() {
        val e = editor("ab\ncd", cursor = 4)
        e.sendKey(KeyType.Named(NamedKeyType.Home), ctrl)
        assertEquals(0, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.End), ctrl)
        assertEquals(5, e.cursor)
    }

    @Test fun `Shift Home and Shift End select to the line edges`() {
        val e = editor("ab\ncd", cursor = 4)
        e.sendKey(KeyType.Named(NamedKeyType.Home), shift)
        assertEquals(TextRange(4, 3), e.state.selection)
        e.sendKey(KeyType.Named(NamedKeyType.End), shift)
        assertEquals(TextRange(4, 5), e.state.selection)
    }

    @Test fun `Ctrl Shift Home selects to the start of the text`() {
        val e = editor("ab\ncd", cursor = 4)
        e.sendKey(KeyType.Named(NamedKeyType.Home), ctrlShift)
        assertEquals(TextRange(4, 0), e.state.selection)
    }

    @Test fun `arrow keys move the cursor`() {
        val e = editor("ab\ncd", cursor = 4)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowLeft), emptySet())
        assertEquals(3, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowRight), emptySet())
        assertEquals(4, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowUp), emptySet())
        assertEquals(1, e.cursor)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowDown), emptySet())
        assertEquals(4, e.cursor)
    }

    @Test fun `Shift arrow keys extend the selection`() {
        val e = editor("abc", cursor = 1)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowRight), shift)
        e.sendKey(KeyType.Named(NamedKeyType.ArrowRight), shift)
        assertEquals(TextRange(1, 3), e.state.selection)
    }

    @Test fun `Left on a selection collapses to its start`() {
        val e = editor("abcdef")
        e.setSelection(1, 4)
        e.moveCursor(-1, 0)
        assertEquals(TextRange(1), e.state.selection)
    }

    @Test fun `Right on a selection collapses to its end`() {
        val e = editor("abcdef")
        e.setSelection(4, 1)
        e.moveCursor(1, 0)
        assertEquals(TextRange(4), e.state.selection)
    }

    @Test fun `collapsing spends the first step of a longer move`() {
        val e = editor("abcdef")
        e.setSelection(1, 3)
        e.moveCursor(2, 0)
        assertEquals(TextRange(4), e.state.selection)
    }

    @Test fun `Up on a selection moves from its active end`() {
        val e = editor("abc\ndef")
        e.setSelection(0, 5)
        e.moveCursor(0, -1)
        assertEquals(TextRange(1), e.state.selection)
    }

    @Test fun `home and end collapse a selection`() {
        val e = editor("ab\ncd")
        e.setSelection(0, 4)
        e.home()
        assertEquals(TextRange(3), e.state.selection)
    }

    @Test fun `selectAll selects everything`() {
        val e = editor("abc", cursor = 1)
        e.selectAll()
        assertEquals(TextRange(0, 3), e.state.selection)
    }

    @Test fun `copy then paste round-trips through the clipboard`() {
        val e = editor("hello")
        e.setSelection(0, 2)
        e.copy()
        e.setSelection(5, 5)
        e.paste()
        assertEquals("hellohe", e.text)
    }

    @Test fun `copy with no selection keeps the clipboard`() {
        val e = editor("hello")
        e.setSelection(0, 2)
        e.copy()
        e.setSelection(3, 3)
        e.copy()
        e.paste()
        assertEquals("helhelo", e.text)
    }

    @Test fun `undo and redo step through edits`() {
        val e = editor()
        e.commitText("a")
        e.undo()
        assertEquals("", e.text)
        e.redo()
        assertEquals("a", e.text)
    }

    @Test fun `getTextAndCursors reports the whole text from offset zero`() {
        val e = editor("hello")
        e.setSelection(1, 3)
        assertEquals(TextAndCursorsType("hello", 0, 1, 3), e.getTextAndCursors())
    }

    @Test fun `setSelection clamps to the text`() {
        val e = editor("abc")
        e.setSelection(-5, 99)
        assertEquals(TextRange(0, 3), e.state.selection)
    }

    @Test fun `replaceContent replaces all the text and sets the selection`() {
        val e = editor("hello world", cursor = 3)
        e.replaceContent("bye", 1, 2)
        assertEquals("bye", e.text)
        assertEquals(TextRange(1, 2), e.state.selection)
    }

    @Test fun `replaceContent keeps a backward selection`() {
        val e = editor("hello")
        e.replaceContent("brick", 4, 1)
        assertEquals(TextRange(4, 1), e.state.selection)
    }

    @Test fun `replaceContent with empty text empties the field`() {
        val e = editor("hello")
        e.replaceContent("", 0, 0)
        assertEquals("", e.text)
        assertEquals(TextRange(0), e.state.selection)
    }

    @Test fun `replaceContent clamps the selection to the new text`() {
        val e = editor("hello")
        e.replaceContent("ab", -5, 99)
        assertEquals(TextRange(0, 2), e.state.selection)
    }

    @Test fun `replaceContent is undone and redone as one edit`() {
        val e = editor("hello", cursor = 2)
        e.replaceContent("brick", 1, 3)
        e.undo()
        assertEquals("hello", e.text)
        e.redo()
        assertEquals("brick", e.text)
    }
}
