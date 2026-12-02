package io.scottmckenzie.brick.textfield

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.textfield.impl.EditorKeyMap
import io.scottmckenzie.brick.textfield.impl.EditorKeyMap.Action

// A TextEditor that keeps its text in memory and calls no platform
// API. Used where there is no real field behind the keyboard, such as demos.
//
// The text lives in [state], so a UI can show it. Copy and paste go through
// [clipboard].
//
// [isWordChar] decides what counts as part of a word for the word actions.
// The page actions move by the rows [viewport] reports, less one, and do
// nothing while it has no rows.
class InMemoryTextEditor(
    val state: TextFieldState,
    private val traits: FieldTraitsType,
    private val isWordChar: (Char) -> Boolean = { !it.isWhitespace() },
    private val clipboard: TextClipboard = InMemoryClipboard(),
    private val viewport: TextViewport = TextViewport(),
) : TextEditor {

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
            val from = (selection.min - count).coerceAtLeast(0)
            replace(from, selection.min, "")
            selection = TextRange(from)
        }
    }

    override fun backspace() {
        if (!state.selection.collapsed) {
            replaceSelection("")
            return
        }
        val cursor = state.selection.start
        deleteLastInsert(cursor - Graphemes.previousBoundary(state.text, cursor))
    }

    private fun deleteRange(from: Int, to: Int) {
        state.edit {
            replace(from, to, "")
            selection = TextRange(from)
        }
    }

    override fun delete() {
        if (!state.selection.collapsed) {
            replaceSelection("")
            return
        }
        val cursor = state.selection.start
        deleteRange(cursor, Graphemes.nextBoundary(state.text, cursor))
    }

    override fun backspaceWord() {
        if (!state.selection.collapsed) {
            replaceSelection("")
            return
        }
        val cursor = state.selection.start
        deleteRange(TextNavigation.previousWordStart(state.text, cursor, isWordChar), cursor)
    }

    override fun deleteWord() {
        if (!state.selection.collapsed) {
            replaceSelection("")
            return
        }
        val cursor = state.selection.start
        deleteRange(cursor, TextNavigation.nextWordEnd(state.text, cursor, isWordChar))
    }

    override fun enter() = replaceSelection("\n")

    override fun tab() = replaceSelection("\t")

    override fun sendKey(key: KeyType, modifiers: Set<ModifierKeyType>) {
        val action = EditorKeyMap.actionFor(key, modifiers) ?: return
        when (action) {
            Action.Backspace -> backspace()
            Action.Delete -> delete()
            Action.BackspaceWord -> backspaceWord()
            Action.DeleteWord -> deleteWord()
            Action.Enter -> enter()
            Action.Tab -> tab()
            Action.SelectAll -> selectAll()
            Action.Copy -> copy()
            Action.Cut -> cut()
            Action.Paste -> paste()
            Action.Undo -> undo()
            Action.Redo -> redo()
            is Action.Type -> commitText(action.text)
            is Action.Move -> moveCursor(action.x, action.y, action.select)
            is Action.Home -> home(action.select)
            is Action.End -> end(action.select)
            is Action.WordPrev -> navigateWordPrev(action.select)
            is Action.WordNext -> navigateWordNext(action.select)
            is Action.DocStart -> navigateDocStart(action.select)
            is Action.DocEnd -> navigateDocEnd(action.select)
            is Action.PageUp -> navigatePageUp(action.select)
            is Action.PageDown -> navigatePageDown(action.select)
            is Action.BlankLinePrev -> navigateBlankLinePrev(action.select)
            is Action.BlankLineNext -> navigateBlankLineNext(action.select)
        }
    }

    // Puts the active end of the selection at [to]. With [select] the anchor
    // stays; otherwise the selection collapses to [to].
    private fun moveActiveEnd(to: Int, select: Boolean) {
        setSelection(if (select) state.selection.start else to, to)
    }

    // Moves by [x] grapheme clusters and [y] lines from the active end. Without
    // [select], a purely horizontal move on a selection spends its first step
    // collapsing to the selection's near edge.
    override fun moveCursor(x: Int, y: Int, select: Boolean) {
        val selection = state.selection
        var from = selection.end
        var xSteps = x
        if (!select && y == 0 && x != 0 && !selection.collapsed) {
            from = if (x < 0) selection.min else selection.max
            xSteps += if (x < 0) 1 else -1
        }
        moveActiveEnd(TextNavigation.move(state.text, from, xSteps, y), select)
    }

    override fun home(select: Boolean) =
        moveActiveEnd(TextNavigation.lineStart(state.text, state.selection.end), select)

    override fun end(select: Boolean) =
        moveActiveEnd(TextNavigation.lineEnd(state.text, state.selection.end), select)

    override fun navigateWordPrev(select: Boolean) =
        moveActiveEnd(TextNavigation.previousWordStart(state.text, state.selection.end, isWordChar), select)

    override fun navigateWordNext(select: Boolean) =
        moveActiveEnd(TextNavigation.nextWordEnd(state.text, state.selection.end, isWordChar), select)

    override fun navigateDocStart(select: Boolean) = moveActiveEnd(0, select)

    override fun navigateDocEnd(select: Boolean) = moveActiveEnd(state.text.length, select)

    private fun movePage(direction: Int, select: Boolean) {
        val rows = viewport.rows ?: return
        moveCursor(0, direction * (rows - 1).coerceAtLeast(1), select)
    }

    override fun navigatePageUp(select: Boolean) = movePage(-1, select)

    override fun navigatePageDown(select: Boolean) = movePage(1, select)

    override fun navigateBlankLinePrev(select: Boolean) =
        moveActiveEnd(TextNavigation.previousBlankLine(state.text, state.selection.end), select)

    override fun navigateBlankLineNext(select: Boolean) =
        moveActiveEnd(TextNavigation.nextBlankLine(state.text, state.selection.end), select)

    override fun selectAll() {
        state.edit { selection = TextRange(0, length) }
    }

    override fun copy() {
        val selection = state.selection
        if (selection.collapsed) return
        clipboard.copy(state.text.substring(selection.min, selection.max))
    }

    override fun cut() {
        if (state.selection.collapsed) return
        copy()
        replaceSelection("")
    }

    override fun paste() = clipboard.paste(::replaceSelection)

    @OptIn(ExperimentalFoundationApi::class)
    override fun undo() = state.undoState.undo()

    @OptIn(ExperimentalFoundationApi::class)
    override fun redo() = state.undoState.redo()

    override fun getTextAndCursors(): TextAndCursorsType = TextAndCursorsType(
        text = state.text.toString(),
        startOffset = 0,
        anchor = state.selection.start,
        active = state.selection.end,
    )

    override fun fieldTraits() = traits

    override fun setSelection(anchor: Int, active: Int) {
        state.edit {
            selection = TextRange(anchor.coerceIn(0, length), active.coerceIn(0, length))
        }
    }

    // Replaces all of the text with [text] and selects [anchor] to [active] in
    // it, as one edit.
    fun replaceContent(text: String, anchor: Int, active: Int) {
        state.edit {
            replace(0, length, text)
            selection = TextRange(anchor.coerceIn(0, length), active.coerceIn(0, length))
        }
    }
}
