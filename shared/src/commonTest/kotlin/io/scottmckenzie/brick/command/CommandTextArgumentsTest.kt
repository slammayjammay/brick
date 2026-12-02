package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import kotlin.test.Test
import kotlin.test.assertEquals

class CommandTextArgumentsTest {

    private fun arguments(command: BrickCommandType): List<Pair<String, String>> =
        CommandText.arguments(command).map { it.name to it.value }

    @Test fun `command without arguments lists none`() {
        assertEquals(emptyList(), arguments(ImeCommandType.Copy))
    }

    @Test fun `Insert quotes its text`() {
        assertEquals(listOf("text" to "\"a\""), arguments(ImeCommandType.Insert("a")))
        assertEquals(listOf("text" to "\" \""), arguments(ImeCommandType.Insert(" ")))
    }

    @Test fun `Notify quotes its text`() {
        assertEquals(listOf("text" to "\"hi\""), arguments(ImeCommandType.Notify("hi")))
    }

    @Test fun `SwitchLayout lists revertAfter as none when unset`() {
        assertEquals(
            listOf("layoutName" to "az", "revertAfter" to "none"),
            arguments(ImeCommandType.SwitchLayout("az", null)),
        )
        assertEquals(
            listOf("layoutName" to "az", "revertAfter" to "2"),
            arguments(ImeCommandType.SwitchLayout("az", 2)),
        )
    }

    @Test fun `SetTarget lists its target as toggle when unset`() {
        assertEquals(listOf("target" to "buffer"), arguments(ImeCommandType.SetTarget(EditTargetType.Buffer)))
        assertEquals(listOf("target" to "toggle"), arguments(ImeCommandType.SetTarget(null)))
    }

    @Test fun `moves list y even when it is the default`() {
        assertEquals(listOf("x" to "3", "y" to "0"), arguments(ImeCommandType.CursorMove(3)))
    }

    @Test fun `Key lists armed modifiers as any active`() {
        assertEquals(
            listOf("key" to "a", "modifiers" to "any active"),
            arguments(ImeCommandType.Key(KeyType.Character('a'))),
        )
    }

    @Test fun `Key lists exact modifiers by name and none when empty`() {
        val a = KeyType.Character('a')
        assertEquals(
            listOf("key" to "a", "modifiers" to "ControlLeft, ShiftLeft"),
            arguments(
                ImeCommandType.Key(
                    a,
                    KeyModifiersType.Exactly(setOf(ModifierKeyType.ShiftLeft, ModifierKeyType.ControlLeft)),
                ),
            ),
        )
        assertEquals(
            listOf("key" to "a", "modifiers" to "none"),
            arguments(ImeCommandType.KeyOrInsert(a, KeyModifiersType.Exactly(emptySet()))),
        )
    }

    @Test fun `ModifierOn lists the modifier`() {
        assertEquals(
            listOf("modifier" to "ShiftLeft"),
            arguments(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft)),
        )
    }

    @Test fun `FindCharNext lists the char escaped and both flags`() {
        assertEquals(
            listOf("char" to "\$space", "sameLine" to "on", "anyCase" to "off"),
            arguments(FindCharCommandType.FindCharNext(' ', FindCharFlags(sameLine = true))),
        )
    }

    @Test fun `FindCharEnterPrev lists both flags`() {
        assertEquals(
            listOf("sameLine" to "off", "anyCase" to "on"),
            arguments(FindCharCommandType.FindCharEnterPrev(FindCharFlags(anyCase = true))),
        )
    }
}
