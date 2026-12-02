package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyCommandsTest {

    private val ctrl = setOf(ModifierKeyType.ControlLeft)
    private val a = KeyType.Character('a')

    @Test fun `a character with no modifiers runs as an Insert`() {
        assertEquals(
            ImeCommandType.Insert("a"),
            KeyCommands.resolve(ImeCommandType.KeyOrInsert(a), emptySet()),
        )
    }

    @Test fun `a character with armed modifiers runs as a Key with those modifiers`() {
        assertEquals(
            ImeCommandType.Key(a, KeyModifiersType.Exactly(ctrl)),
            KeyCommands.resolve(ImeCommandType.KeyOrInsert(a), ctrl),
        )
    }

    @Test fun `a character with its own modifiers runs as a Key and ignores the armed ones`() {
        val command = ImeCommandType.KeyOrInsert(a, KeyModifiersType.Exactly(ctrl))
        assertEquals(
            ImeCommandType.Key(a, KeyModifiersType.Exactly(ctrl)),
            KeyCommands.resolve(command, setOf(ModifierKeyType.ShiftLeft)),
        )
    }

    @Test fun `an Insert types its text`() {
        assertEquals("ab", KeyCommands.insertedText(ImeCommandType.Insert("ab"), emptySet()))
    }

    @Test fun `a character with no modifiers types itself`() {
        assertEquals("a", KeyCommands.insertedText(ImeCommandType.KeyOrInsert(a), emptySet()))
    }

    @Test fun `a character with armed modifiers types nothing`() {
        assertNull(KeyCommands.insertedText(ImeCommandType.KeyOrInsert(a), ctrl))
    }

    @Test fun `a named key types nothing`() {
        val enter = KeyType.Named(NamedKeyType.Enter)
        assertNull(KeyCommands.insertedText(ImeCommandType.KeyOrInsert(enter), emptySet()))
    }

    @Test fun `a command that is not an insert types nothing`() {
        assertNull(KeyCommands.insertedText(ImeCommandType.Backspace, emptySet()))
    }

    @Test fun `a sequence types nothing`() {
        val sequence = BrickCommandSequenceType(listOf(ImeCommandType.Insert("a")))
        assertNull(KeyCommands.insertedText(sequence, emptySet()))
    }

    @Test fun `a named key runs as a Key`() {
        val enter = KeyType.Named(NamedKeyType.Enter)
        assertEquals(
            ImeCommandType.Key(enter, KeyModifiersType.Exactly(emptySet())),
            KeyCommands.resolve(ImeCommandType.KeyOrInsert(enter), emptySet()),
        )
    }
}
