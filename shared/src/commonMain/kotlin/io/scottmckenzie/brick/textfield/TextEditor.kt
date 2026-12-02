package io.scottmckenzie.brick.textfield

import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType

// The keyboard's connection to the focused text field. Each platform implements
// this over its own editing API. Tests pass their own.
interface TextEditor {
    // Returns how many deletion-units [text] took, for deleteLastInsert
    // to reverse later -- 0 if nothing was actually committed.
    fun commitText(text: String): Int
    fun deleteLastInsert(count: Int)
    fun backspace()
    fun delete()
    fun backspaceWord()
    fun deleteWord()
    fun enter()
    fun tab()
    // Sends a single key with an explicit set of modifiers, as one atomic
    // keydown/keyup. Unlike moveCursor's magnitude-driven cursor dragging, the
    // receiving app decides what this means (cursor movement, scrolling, a
    // shortcut, focus navigation, etc).
    fun sendKey(key: KeyType, modifiers: Set<ModifierKeyType>)
    // With [select], the selection's anchor stays and only its active end
    // moves. Without it, a selection collapses first, like in a text editor.
    fun moveCursor(x: Int, y: Int, select: Boolean = false)
    fun home(select: Boolean = false)
    fun end(select: Boolean = false)
    fun navigateWordPrev(select: Boolean = false)
    fun navigateWordNext(select: Boolean = false)
    fun navigateDocStart(select: Boolean = false)
    fun navigateDocEnd(select: Boolean = false)
    fun navigatePageUp(select: Boolean = false)
    fun navigatePageDown(select: Boolean = false)
    fun navigateBlankLinePrev(select: Boolean = false)
    fun navigateBlankLineNext(select: Boolean = false)
    fun selectAll()
    fun copy()
    fun cut()
    fun paste()
    fun undo()
    fun redo()
    fun getTextAndCursors(): TextAndCursorsType
    fun setSelection(anchor: Int, active: Int)


    fun fieldTraits(): FieldTraitsType
}
