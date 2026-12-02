package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.EditTargetType
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.DisplayTextException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommandCatalogTest {

    @Test
    fun `each dropdown heading sits on the first command of its group`() {
        assertEquals(
            mapOf(
                CommandNameType.Insert to "editor_command_group_basic_editing",
                CommandNameType.ModifierOn to "editor_command_group_keys_with_modifiers",
                CommandNameType.ShowImeSwitcher to "editor_command_group_misc",
                CommandNameType.FindCharNext to "editor_command_group_find_char",
                CommandNameType.SetTarget to "editor_command_group_buffer",
            ),
            CommandCatalog.headers,
        )
    }

    private fun build(name: CommandNameType, values: Map<String, CommandFieldValueType>) =
        CommandCatalog.spec(name).build(values)

    @Test
    fun `Insert builds from its text field`() {
        val command = build(
            CommandNameType.Insert,
            mapOf("text" to CommandFieldValueType.StringValue("hello")),
        )
        assertEquals(ImeCommandType.Insert("hello"), command)
    }

    @Test
    fun `SetTarget builds a target, or a toggle`() {
        fun setTarget(choice: String) =
            build(CommandNameType.SetTarget, mapOf("target" to CommandFieldValueType.ChoiceValue(choice)))
        assertEquals(ImeCommandType.SetTarget(EditTargetType.Host), setTarget("host"))
        assertEquals(ImeCommandType.SetTarget(EditTargetType.Buffer), setTarget("buffer"))
        assertEquals(ImeCommandType.SetTarget(null), setTarget("toggle"))
    }

    @Test
    fun `Backspace ignores its empty field map`() {
        assertEquals(ImeCommandType.Backspace, build(CommandNameType.Backspace, emptyMap()))
    }

    @Test
    fun `Key with the modifier override off inherits active modifiers`() {
        val command = build(
            CommandNameType.Key,
            mapOf(
                "key" to CommandFieldValueType.StringValue("a"),
                "modifiers" to CommandFieldValueType.GatedMultiChoiceValue(null),
            ),
        )
        assertEquals(ImeCommandType.Key(KeyType.Character('a'), KeyModifiersType.Armed), command)
    }

    @Test
    fun `Key with the modifier override on forces exactly that set`() {
        val command = build(
            CommandNameType.Key,
            mapOf(
                "key" to CommandFieldValueType.StringValue("a"),
                "modifiers" to CommandFieldValueType.GatedMultiChoiceValue(setOf("ShiftLeft")),
            ),
        )
        assertEquals(ImeCommandType.Key(KeyType.Character('a'), KeyModifiersType.Exactly(setOf(ModifierKeyType.ShiftLeft))), command)
    }

    @Test
    fun `Key rejects a shifted symbol as the key value`() {
        assertFailsWith<IllegalArgumentException> {
            build(
                CommandNameType.Key,
                mapOf(
                    "key" to CommandFieldValueType.StringValue(":"),
                    "modifiers" to CommandFieldValueType.GatedMultiChoiceValue(null),
                ),
            )
        }
    }

    @Test
    fun `ModifierOn requires a chosen modifier`() {
        assertFailsWith<IllegalStateException> {
            build(
                CommandNameType.ModifierOn,
                mapOf("modifier" to CommandFieldValueType.ChoiceValue(null)),
            )
        }
    }

    @Test
    fun `SwitchLayout leaves revertAfter null when blank`() {
        val command = build(
            CommandNameType.SwitchLayout,
            mapOf(
                "layoutName" to CommandFieldValueType.StringValue("numbers"),
                "revertAfter" to CommandFieldValueType.StringValue(""),
            ),
        )
        assertEquals(ImeCommandType.SwitchLayout("numbers", null), command)
    }

    @Test
    fun `SwitchLayout parses a numeric revertAfter`() {
        val command = build(
            CommandNameType.SwitchLayout,
            mapOf(
                "layoutName" to CommandFieldValueType.StringValue("numbers"),
                "revertAfter" to CommandFieldValueType.StringValue("3"),
            ),
        )
        assertEquals(ImeCommandType.SwitchLayout("numbers", 3), command)
    }

    @Test
    fun `CursorMove defaults y to zero when blank`() {
        val command = build(
            CommandNameType.CursorMove,
            mapOf(
                "x" to CommandFieldValueType.StringValue("2"),
                "y" to CommandFieldValueType.StringValue(""),
            ),
        )
        assertEquals(ImeCommandType.CursorMove(2, 0), command)
    }

    @Test
    fun `SelectionMoveAnchor builds from x and y`() {
        val command = build(
            CommandNameType.SelectionMoveAnchor,
            mapOf(
                "x" to CommandFieldValueType.StringValue("-2"),
                "y" to CommandFieldValueType.StringValue("1"),
            ),
        )
        assertEquals(ImeCommandType.SelectionMoveAnchor(-2, 1), command)
    }

    @Test
    fun `SelectionMoveActive defaults y to zero when blank`() {
        val command = build(
            CommandNameType.SelectionMoveActive,
            mapOf(
                "x" to CommandFieldValueType.StringValue("3"),
                "y" to CommandFieldValueType.StringValue(""),
            ),
        )
        assertEquals(ImeCommandType.SelectionMoveActive(3, 0), command)
    }

    @Test
    fun `FindCharNext reads its target and flags`() {
        val command = build(
            CommandNameType.FindCharNext,
            mapOf(
                "target" to CommandFieldValueType.StringValue("x"),
                "flags" to CommandFieldValueType.MultiChoiceValue(setOf("sameLine")),
            ),
        )
        assertEquals(
            FindCharCommandType.FindCharNext('x', FindCharFlags(sameLine = true, anyCase = false)),
            command,
        )
    }

    @Test
    fun `FindCharNext rejects more than one character`() {
        assertFailsWith<DisplayTextException> {
            build(
                CommandNameType.FindCharNext,
                mapOf(
                    "target" to CommandFieldValueType.StringValue("xy"),
                    "flags" to CommandFieldValueType.MultiChoiceValue(emptySet()),
                ),
            )
        }
    }

    @Test
    fun `FindCharEnterPrev has only a flags field`() {
        val command = build(
            CommandNameType.FindCharEnterPrev,
            mapOf("flags" to CommandFieldValueType.MultiChoiceValue(setOf("anyCase"))),
        )
        assertEquals(
            FindCharCommandType.FindCharEnterPrev(FindCharFlags(sameLine = false, anyCase = true)),
            command,
        )
    }
}
