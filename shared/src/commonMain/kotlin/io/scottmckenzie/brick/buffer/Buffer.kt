package io.scottmckenzie.brick.buffer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import io.scottmckenzie.brick.textfield.InMemoryTextEditor
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.textfield.TextViewport

// Text the keyboard edits in memory instead of in the host field. Nothing in
// it is saved to disk.
class Buffer(clipboard: TextClipboard = InMemoryClipboard()) {
    val text = TextFieldState()

    // What the buffer view shows, for the editor's page moves.
    val viewport = TextViewport()
    val editor = InMemoryTextEditor(text, FieldTraitsType.Plain, clipboard = clipboard, viewport = viewport)

    // The view's zoom, kept here so it outlasts the view. [reset] keeps it.
    var zoom = 1f

    // Whether the owner is editing the buffer. Only changes how the view draws.
    var focused by mutableStateOf(false)
        private set

    // Whether touching the buffer view moves the selection's anchor instead
    // of its active end. Commands never look at it. Off whenever there is no
    // selection, so a new selection starts out moving its active end.
    var movesAnchor by mutableStateOf(false)
        private set

    fun focus(on: Boolean) {
        focused = on
    }

    // Does nothing with no selection.
    fun switchMovingEnd() {
        if (!text.selection.collapsed) movesAnchor = !movesAnchor
    }

    // Selection collapses in a command or in [moveSelection], and grows back
    // only in a command. [moveSelection] drops the switch itself, so the owner
    // only has to call this before each command.
    fun dropSwitchIfCollapsed() {
        if (text.selection.collapsed) movesAnchor = false
    }

    // For a buffer view touch, which edits the selection like a command does.
    fun moveSelection(anchor: Int, active: Int) {
        editor.setSelection(anchor, active)
        dropSwitchIfCollapsed()
    }

    fun replaceContent(text: String, anchor: Int, active: Int) {
        editor.replaceContent(text, anchor, active)
        movesAnchor = false
    }

    // Empties the text and its undo history.
    @OptIn(ExperimentalFoundationApi::class)
    fun reset() {
        text.edit { replace(0, length, "") }
        text.undoState.clearHistory()
        movesAnchor = false
    }
}
