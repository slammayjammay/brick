package io.scottmckenzie.brick.textfield

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.fieldtraits.FieldCapitalizationType
import io.scottmckenzie.brick.fieldtraits.FieldEnterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldLinesType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType

// An in-memory TextEditor for tests: a text buffer and a cursor, no
// InputConnection and no platform of any kind. Enough to assert what the
// keyboard did to the text, which is what most BrickKeyboard tests
// actually want.
//
// commitText returns the string's length, matching Android's InputConnection
// (UTF-16 units, so an astral emoji counts as two). Everything the fake
// cannot meaningfully model -- copy, cut, paste, undo, redo, sendKey, and
// the delete, word, line and document actions -- is
// recorded in [calls] instead, so a test can assert the command was issued.
// A plain single-line text field.
internal val TEST_TEXT_TRAITS = FieldTraitsType(
    kind = FieldKindType.Text,
    enter = FieldEnterType.Default,
    capitalization = FieldCapitalizationType.None,
    lines = FieldLinesType.Single,
    visibility = FieldVisibilityType.Visible,
    platformExtras = emptySet(),
)

internal class FakeTextEditor(
    initialText: String = "",
    // A var so a test can model a different field gaining focus.
    var traits: FieldTraitsType = TEST_TEXT_TRAITS,
    // When set, getTextAndCursors() throws -- models the large-field /
    // TransactionTooLargeException path that FieldReader guards against. A var
    // so a test can let one read fail and the next succeed.
    var readThrows: Boolean = false,
) : TextEditor {

    private val state = TextFieldState(initialText, TextRange(initialText.length))

    val text get() = state.text.toString()
    val selection get() = state.selection.start to state.selection.end
    val calls = mutableListOf<String>()
    // How many times the whole field has been read (getTextAndCursors).
    var reads = 0
        private set

    private fun replaceSelection(with: String) {
        state.edit {
            val start = selection.min
            replace(start, selection.max, with)
            selection = TextRange(start + with.length)
        }
    }

    override fun commitText(text: String): Int {
        replaceSelection(text)
        return text.length
    }

    override fun deleteLastInsert(count: Int) {
        if (count <= 0) return
        state.edit {
            val from = (selection.start - count).coerceAtLeast(0)
            replace(from, selection.start, "")
            selection = TextRange(from)
        }
    }

    override fun backspace() {
        if (!state.selection.collapsed) {
            replaceSelection("")
            return
        }
        deleteLastInsert(1)
    }

    override fun enter() = replaceSelection("\n")

    override fun tab() = replaceSelection("\t")

    override fun sendKey(key: KeyType, modifiers: Set<ModifierKeyType>) {
        val name = when (key) {
            is KeyType.Character -> key.char.toString()
            is KeyType.Named -> key.key.name
            is KeyType.Modifier -> key.modifier.name
        }
        calls += "sendKey($name, ${modifiers.map { it.name }.sorted()})"
    }

    override fun moveCursor(x: Int, y: Int, select: Boolean) {
        calls += if (select) "moveCursor($x, $y, select)" else "moveCursor($x, $y)"
        state.edit {
            selection = TextRange((selection.start + x).coerceIn(0, length))
        }
    }

    override fun selectAll() {
        state.edit { selection = TextRange(0, length) }
    }

    override fun delete() { calls += "delete" }
    override fun backspaceWord() { calls += "backspaceWord" }
    override fun deleteWord() { calls += "deleteWord" }
    override fun home(select: Boolean) { calls += "home($select)" }
    override fun end(select: Boolean) { calls += "end($select)" }
    override fun navigateWordPrev(select: Boolean) { calls += "navigateWordPrev($select)" }
    override fun navigateWordNext(select: Boolean) { calls += "navigateWordNext($select)" }
    override fun navigateDocStart(select: Boolean) { calls += "navigateDocStart($select)" }
    override fun navigateDocEnd(select: Boolean) { calls += "navigateDocEnd($select)" }
    override fun navigatePageUp(select: Boolean) { calls += "navigatePageUp($select)" }
    override fun navigatePageDown(select: Boolean) { calls += "navigatePageDown($select)" }
    override fun navigateBlankLinePrev(select: Boolean) { calls += "navigateBlankLinePrev($select)" }
    override fun navigateBlankLineNext(select: Boolean) { calls += "navigateBlankLineNext($select)" }
    override fun cut() { calls += "cut" }

    override fun copy() { calls += "copy" }
    override fun paste() { calls += "paste" }
    override fun undo() { calls += "undo" }
    override fun redo() { calls += "redo" }

    override fun getTextAndCursors(): TextAndCursorsType {
        reads += 1
        if (readThrows) throw RuntimeException("simulated field read failure")
        return TextAndCursorsType(text, startOffset = 0, anchor = state.selection.start, active = state.selection.end)
    }

    override fun fieldTraits() = traits

    override fun setSelection(anchor: Int, active: Int) {
        state.edit {
            selection = TextRange(anchor.coerceIn(0, length), active.coerceIn(0, length))
        }
    }
}
