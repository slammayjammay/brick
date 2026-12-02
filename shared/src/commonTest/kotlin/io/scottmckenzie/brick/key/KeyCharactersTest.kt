package io.scottmckenzie.brick.key

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeyCharactersTest {

    @Test fun `lowercase letters, digits, symbols and space are character keys`() {
        for (char in "az09`-=[]\\;',./ ") assertTrue(isCharacterKey(char), "'$char'")
    }

    @Test fun `uppercase, shifted symbols and other characters are not character keys`() {
        for (char in "A!~:\t\u00e9") assertFalse(isCharacterKey(char), "'$char'")
        assertFailsWith<IllegalArgumentException> { KeyType.Character('A') }
    }

    @Test fun `Shift uppercases letters and maps digits and symbols on a US layout`() {
        assertEquals('Q', KeyType.Character('q').shiftedChar)
        assertEquals('!', KeyType.Character('1').shiftedChar)
        assertEquals('"', KeyType.Character('\'').shiftedChar)
        assertEquals(' ', KeyType.Character(' ').shiftedChar)
    }

    @Test fun `a key stands for its character or the whitespace it names`() {
        assertEquals('a', KeyType.Character('a').textChar)
        assertEquals('\t', KeyType.Named(NamedKeyType.Tab).textChar)
        assertEquals('\n', KeyType.Named(NamedKeyType.Enter).textChar)
        assertEquals(' ', KeyType.Named(NamedKeyType.Space).textChar)
        assertNull(KeyType.Named(NamedKeyType.Escape).textChar)
        assertNull(KeyType.Modifier(ModifierKeyType.ShiftLeft).textChar)
    }
}
