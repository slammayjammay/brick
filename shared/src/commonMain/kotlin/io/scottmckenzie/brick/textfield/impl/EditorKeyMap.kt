package io.scottmckenzie.brick.textfield.impl

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierFamilyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.key.shiftedChar

// What a named key means to a text editor, for editors with no app behind them
// to interpret keys.
internal object EditorKeyMap {

    // What a physical-style key press asks a text editor to do. [select] means
    // the selection's anchor stays and only its active end moves.
    sealed interface Action {
        data object Backspace : Action
        data object Delete : Action
        data object BackspaceWord : Action
        data object DeleteWord : Action
        data object Enter : Action
        data object Tab : Action
        data object SelectAll : Action
        data object Copy : Action
        data object Cut : Action
        data object Paste : Action
        data object Undo : Action
        data object Redo : Action
        data class Type(val text: String) : Action
        data class Move(val x: Int, val y: Int, val select: Boolean) : Action
        data class Home(val select: Boolean) : Action
        data class End(val select: Boolean) : Action
        data class WordPrev(val select: Boolean) : Action
        data class WordNext(val select: Boolean) : Action
        data class DocStart(val select: Boolean) : Action
        data class DocEnd(val select: Boolean) : Action
        data class PageUp(val select: Boolean) : Action
        data class PageDown(val select: Boolean) : Action
        data class BlankLinePrev(val select: Boolean) : Action
        data class BlankLineNext(val select: Boolean) : Action
    }

    // The action a key press means, or null when it means nothing to an
    // editor. Modifiers must match exactly: Ctrl+Alt+A is not Select All. Left
    // and right variants of a modifier count the same, and Shift is ignored by
    // Ctrl+Backspace and Ctrl+Delete. Alt and Meta bindings are not
    // recognized. Letter keys are lowercase, so Ctrl+Shift+Z is "z" with both.
    // A key with no binding types its character, shifted if Shift is held.
    fun actionFor(key: KeyType, modifiers: Set<ModifierKeyType>): Action? {
        val families = modifiers.map { it.family }.toSet()
        val shift = ModifierFamilyType.Shift in families
        if (ModifierFamilyType.Alt in families || ModifierFamilyType.Meta in families) return null
        if (ModifierFamilyType.Control in families) return ctrlAction(key, shift)
        return plainAction(key, shift) ?: typedText(key, shift)?.let { Action.Type(it) }
    }

    private fun typedText(key: KeyType, shift: Boolean): String? = when (key) {
        is KeyType.Character -> (if (shift) key.shiftedChar else key.char).toString()
        is KeyType.Named -> if (key.key == NamedKeyType.Space) " " else null
        is KeyType.Modifier -> null
    }

    private fun plainAction(key: KeyType, shift: Boolean): Action? {
        val named = (key as? KeyType.Named)?.key ?: return null
        return when (named) {
            NamedKeyType.ArrowLeft -> Action.Move(-1, 0, shift)
            NamedKeyType.ArrowRight -> Action.Move(1, 0, shift)
            NamedKeyType.ArrowUp -> Action.Move(0, -1, shift)
            NamedKeyType.ArrowDown -> Action.Move(0, 1, shift)
            NamedKeyType.Home -> Action.Home(shift)
            NamedKeyType.End -> Action.End(shift)
            NamedKeyType.PageUp -> Action.PageUp(shift)
            NamedKeyType.PageDown -> Action.PageDown(shift)
            else -> if (shift) null else when (named) {
                NamedKeyType.Backspace -> Action.Backspace
                NamedKeyType.Delete -> Action.Delete
                NamedKeyType.Enter -> Action.Enter
                NamedKeyType.Tab -> Action.Tab
                else -> null
            }
        }
    }

    private fun ctrlAction(key: KeyType, shift: Boolean): Action? = when (key) {
        is KeyType.Named -> when (key.key) {
            NamedKeyType.ArrowLeft -> Action.WordPrev(shift)
            NamedKeyType.ArrowRight -> Action.WordNext(shift)
            NamedKeyType.ArrowUp -> Action.BlankLinePrev(shift)
            NamedKeyType.ArrowDown -> Action.BlankLineNext(shift)
            NamedKeyType.Home -> Action.DocStart(shift)
            NamedKeyType.End -> Action.DocEnd(shift)
            NamedKeyType.Backspace -> Action.BackspaceWord
            NamedKeyType.Delete -> Action.DeleteWord
            else -> null
        }
        is KeyType.Character -> when (key.char) {
            'z' -> if (shift) Action.Redo else Action.Undo
            else -> if (shift) null else when (key.char) {
                'a' -> Action.SelectAll
                'c' -> Action.Copy
                'x' -> Action.Cut
                'v' -> Action.Paste
                'y' -> Action.Redo
                else -> null
            }
        }
        is KeyType.Modifier -> null
    }
}
