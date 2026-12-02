package io.scottmckenzie.brick.textfield.impl

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.textfield.impl.EditorKeyMap.Action
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EditorKeyMapTest {

    private val ctrl = setOf(ModifierKeyType.ControlLeft)
    private val shift = setOf(ModifierKeyType.ShiftLeft)

    @Test fun `Ctrl letters map to the clipboard and history actions`() {
        assertEquals(Action.SelectAll, EditorKeyMap.actionFor(KeyType.Character('a'), ctrl))
        assertEquals(Action.Copy, EditorKeyMap.actionFor(KeyType.Character('c'), ctrl))
        assertEquals(Action.Cut, EditorKeyMap.actionFor(KeyType.Character('x'), ctrl))
        assertEquals(Action.Paste, EditorKeyMap.actionFor(KeyType.Character('v'), ctrl))
        assertEquals(Action.Undo, EditorKeyMap.actionFor(KeyType.Character('z'), ctrl))
        assertEquals(Action.Redo, EditorKeyMap.actionFor(KeyType.Character('y'), ctrl))
    }

    @Test fun `Ctrl Shift Z is redo`() {
        assertEquals(Action.Redo, EditorKeyMap.actionFor(KeyType.Character('z'), ctrl + shift))
    }

    @Test fun `left and right modifiers count the same`() {
        assertEquals(Action.SelectAll, EditorKeyMap.actionFor(KeyType.Character('a'), setOf(ModifierKeyType.ControlRight)))
        assertEquals(Action.Home(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Home), setOf(ModifierKeyType.ShiftRight)))
    }

    @Test fun `extra modifiers match nothing`() {
        assertNull(EditorKeyMap.actionFor(KeyType.Character('a'), ctrl + setOf(ModifierKeyType.AltLeft)))
        assertNull(EditorKeyMap.actionFor(KeyType.Character('a'), ctrl + shift))
        assertNull(EditorKeyMap.actionFor(KeyType.Character('c'), ctrl + setOf(ModifierKeyType.MetaLeft)))
        assertNull(EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.PageUp), ctrl))
    }

    @Test fun `Meta bindings are not recognized`() {
        assertNull(EditorKeyMap.actionFor(KeyType.Character('a'), setOf(ModifierKeyType.MetaLeft)))
        assertNull(EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowLeft), setOf(ModifierKeyType.MetaRight)))
    }

    @Test fun `a letter types itself, in uppercase with Shift`() {
        assertEquals(Action.Type("a"), EditorKeyMap.actionFor(KeyType.Character('a'), emptySet()))
        assertEquals(Action.Type("A"), EditorKeyMap.actionFor(KeyType.Character('a'), shift))
    }

    @Test fun `digits and symbols type themselves, shifted with Shift`() {
        assertEquals(Action.Type("1"), EditorKeyMap.actionFor(KeyType.Character('1'), emptySet()))
        val shifted = mapOf(
            "1" to "!", "2" to "@", "3" to "#", "4" to "$", "5" to "%",
            "6" to "^", "7" to "&", "8" to "*", "9" to "(", "0" to ")",
            "`" to "~", "-" to "_", "=" to "+", "[" to "{", "]" to "}",
            "\\" to "|", ";" to ":", "'" to "\"", "," to "<", "." to ">", "/" to "?",
        )
        for ((key, text) in shifted) {
            val typed = KeyType.Character(key.single())
            assertEquals(Action.Type(text), EditorKeyMap.actionFor(typed, shift), "Shift+$key")
            assertEquals(Action.Type(key), EditorKeyMap.actionFor(typed, emptySet()), key)
        }
    }

    @Test fun `Space and the space key type a space, with or without Shift`() {
        assertEquals(Action.Type(" "), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Space), emptySet()))
        assertEquals(Action.Type(" "), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Space), shift))
        assertEquals(Action.Type(" "), EditorKeyMap.actionFor(KeyType.Character(' '), shift))
    }

    @Test fun `a typed key with Ctrl, Alt or Meta means nothing`() {
        assertNull(EditorKeyMap.actionFor(KeyType.Character('q'), ctrl))
        assertNull(EditorKeyMap.actionFor(KeyType.Character('q'), setOf(ModifierKeyType.AltLeft)))
        assertNull(EditorKeyMap.actionFor(KeyType.Character('1'), setOf(ModifierKeyType.MetaLeft)))
        assertNull(EditorKeyMap.actionFor(KeyType.Character('1'), ctrl + shift))
    }

    @Test fun `Shift with a delete or confirm key means nothing`() {
        assertNull(EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Backspace), shift))
        assertNull(EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Enter), shift))
        assertNull(EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Escape), emptySet()))
    }

    @Test fun `plain keys map to the basic actions`() {
        assertEquals(Action.Backspace, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Backspace), emptySet()))
        assertEquals(Action.Delete, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Delete), emptySet()))
        assertEquals(Action.Enter, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Enter), emptySet()))
        assertEquals(Action.Tab, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Tab), emptySet()))
    }

    @Test fun `Ctrl Backspace and Ctrl Delete delete a word`() {
        assertEquals(Action.BackspaceWord, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Backspace), ctrl))
        assertEquals(Action.DeleteWord, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Delete), ctrl))
    }

    @Test fun `Shift does not change Ctrl Backspace and Ctrl Delete`() {
        assertEquals(Action.BackspaceWord, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Backspace), ctrl + shift))
        assertEquals(Action.DeleteWord, EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Delete), ctrl + shift))
    }

    @Test fun `arrow keys move one step and Shift selects`() {
        assertEquals(Action.Move(-1, 0, false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowLeft), emptySet()))
        assertEquals(Action.Move(1, 0, false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowRight), emptySet()))
        assertEquals(Action.Move(0, -1, false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowUp), emptySet()))
        assertEquals(Action.Move(0, 1, true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowDown), shift))
    }

    @Test fun `Home and End go by line, or by text with Ctrl`() {
        assertEquals(Action.Home(false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Home), emptySet()))
        assertEquals(Action.End(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.End), shift))
        assertEquals(Action.DocStart(false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.Home), ctrl))
        assertEquals(Action.DocEnd(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.End), ctrl + shift))
    }

    @Test fun `Ctrl Left and Right move by word`() {
        assertEquals(Action.WordPrev(false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowLeft), ctrl))
        assertEquals(Action.WordNext(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowRight), ctrl + shift))
    }

    @Test fun `Ctrl Up and Down move by blank line`() {
        assertEquals(Action.BlankLinePrev(false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowUp), ctrl))
        assertEquals(Action.BlankLineNext(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.ArrowDown), ctrl + shift))
    }

    @Test fun `Page Up and Page Down move by page and Shift selects`() {
        assertEquals(Action.PageUp(false), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.PageUp), emptySet()))
        assertEquals(Action.PageDown(true), EditorKeyMap.actionFor(KeyType.Named(NamedKeyType.PageDown), shift))
    }
}
