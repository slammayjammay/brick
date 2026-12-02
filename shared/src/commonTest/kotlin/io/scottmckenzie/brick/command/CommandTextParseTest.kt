package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommandTextParseTest {

    private fun assertParses(cases: List<Pair<String, BrickCommandType>>) {
        for ((text, command) in cases) assertEquals(command, CommandText.parse(text), text)
    }

    private fun assertFails(texts: List<String>) {
        for (text in texts) {
            assertFailsWith<CommandTextException>("expected failure for: $text") { CommandText.parse(text) }
        }
    }

    @Test fun `commands with no values`() = assertParses(listOf(
        "\$SelectAllText" to ImeCommandType.SelectAllText,
        "\$Copy" to ImeCommandType.Copy,
        "\$Paste" to ImeCommandType.Paste,
        "\$Undo" to ImeCommandType.Undo,
        "\$Redo" to ImeCommandType.Redo,
        "\$UndoLastInsert" to ImeCommandType.UndoLastInsert,
    ))

    @Test fun `SetTarget reads an optional target`() {
        assertParses(listOf(
            "\$SetTarget" to ImeCommandType.SetTarget(null),
            "\$SetTarget:host" to ImeCommandType.SetTarget(EditTargetType.Host),
            "\$SetTarget:buffer" to ImeCommandType.SetTarget(EditTargetType.Buffer),
        ))
        assertFails(listOf("\$SetTarget:", "\$SetTarget:Host", "\$SetTarget:other"))
    }

    @Test fun `SwitchLayout reads a layout name and an optional count`() {
        assertParses(listOf(
            "\$SwitchLayout:upper" to ImeCommandType.SwitchLayout("upper", revertAfter = null),
            "\$SwitchLayout:upper:1" to ImeCommandType.SwitchLayout("upper", revertAfter = 1),
            "\$SwitchLayout:upper:3" to ImeCommandType.SwitchLayout("upper", revertAfter = 3),
        ))
        assertFails(listOf("\$SwitchLayout:upper:0", "\$SwitchLayout:upper:-1"))
    }

    @Test fun `SwitchLayout count that is not a whole number throws`() = assertFails(listOf(
        "\$SwitchLayout:upper:abc",
        "\$SwitchLayout:upper:",
        "\$SwitchLayout:upper:1.5",
        "\$SwitchLayout:upper: 1",
        "\$SwitchLayout:upper:99999999999",
    ))

    // y is 0 when left out.
    @Test fun `move commands read x and an optional y`() = assertParses(listOf(
        "\$CursorMove:3" to ImeCommandType.CursorMove(3, 0),
        "\$CursorMove:-3" to ImeCommandType.CursorMove(-3, 0),
        "\$CursorMove:2:0" to ImeCommandType.CursorMove(2, 0),
        "\$CursorMove:0:1" to ImeCommandType.CursorMove(0, 1),
        "\$CursorMove:0:-2" to ImeCommandType.CursorMove(0, -2),
        "\$CursorMove:3:-1" to ImeCommandType.CursorMove(3, -1),
        "\$SelectionMoveAnchor:-2" to ImeCommandType.SelectionMoveAnchor(-2, 0),
        "\$SelectionMoveAnchor:3:-1" to ImeCommandType.SelectionMoveAnchor(3, -1),
        "\$SelectionMoveActive:4" to ImeCommandType.SelectionMoveActive(4, 0),
        "\$SelectionMoveActive:0:2" to ImeCommandType.SelectionMoveActive(0, 2),
    ))

    private val moveNames = listOf("CursorMove", "SelectionMoveAnchor", "SelectionMoveActive")

    @Test fun `move commands with a bad x or y throw`() {
        for (name in moveNames) {
            assertFails(listOf(
                "\$$name:abc",
                "\$$name:",
                "\$$name:1.5",
                "\$$name: 1",
                "\$$name:99999999999",
                "\$$name::1",
                "\$$name:1:abc",
                "\$$name:1:",
                "\$$name:1:1.5",
                "\$$name:1:99999999999",
            ))
        }
    }

    @Test fun `move command errors name the command and the bad part`() {
        for (name in moveNames) {
            val x = assertFailsWith<CommandTextException> { CommandText.parse("\$$name:abc") }
            assertEquals("command_move_x_invalid($name, abc)", x.text.flat())
            val y = assertFailsWith<CommandTextException> { CommandText.parse("\$$name:1:abc") }
            assertEquals("command_move_y_invalid($name, 1:abc)", y.text.flat())
        }
    }

    @Test fun `Key reads a key and its modifiers`() {
        assertParses(listOf(
            "\$Key:c:ControlLeft" to ImeCommandType.Key(
                KeyType.Character('c'),
                KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft)),
            ),
        ))
        // Symbols that need Shift are not keys.
        assertFails(listOf("\$Key:zz", "\$Key:|", "\$Key:\$colon", "\$KeyOrInsert:|"))
    }

    @Test fun `KeyOrInsert reads a key and its modifiers like Key`() {
        val c = KeyType.Character('c')
        assertParses(listOf(
            "\$KeyOrInsert:c" to ImeCommandType.KeyOrInsert(c, KeyModifiersType.Armed),
            "\$KeyOrInsert:c:" to ImeCommandType.KeyOrInsert(c, KeyModifiersType.Exactly(emptySet())),
            "\$KeyOrInsert:c:Control,ShiftLeft" to ImeCommandType.KeyOrInsert(
                c,
                KeyModifiersType.Exactly(setOf(ModifierKeyType.ControlLeft, ModifierKeyType.ShiftLeft)),
            ),
        ))
        assertFails(listOf(
            "\$KeyOrInsert:zz",
            "\$KeyOrInsert:c:NotAModifier",
            "\$KeyOrInsert:c:Control,",
        ))
    }

    @Test fun `Insert reads everything after its colon as text`() = assertParses(listOf(
        "\$Insert:abc" to ImeCommandType.Insert("abc"),
        "\$Insert:" to ImeCommandType.Insert(""),
        "\$Insert:a:b" to ImeCommandType.Insert("a:b"),
        "\$Insert:\$Backspace" to ImeCommandType.Insert("\$Backspace"),
        "\$Insert:\$Insert:x" to ImeCommandType.Insert("\$Insert:x"),
        "\$Insert" to ImeCommandType.Insert("\$Insert"),
    ))

    // Everything after the first colon is the message.
    @Test fun `Notify reads its whole message`() = assertParses(listOf(
        "\$Notify:hello" to ImeCommandType.Notify("hello"),
        "\$Notify:" to ImeCommandType.Notify(""),
        "\$Notify:foo:bar" to ImeCommandType.Notify("foo:bar"),
    ))

    @Test fun `FindChar reads a target and flags`() = assertParses(listOf(
        "\$FindCharNext:j" to FindCharCommandType.FindCharNext('j', FindCharFlags()),
        "\$FindCharPrev:j:sameLine,anyCase" to
            FindCharCommandType.FindCharPrev('j', FindCharFlags(sameLine = true, anyCase = true)),
        "\$FindCharNext:j:" to FindCharCommandType.FindCharNext('j', FindCharFlags()),
        "\$FindCharNext:j:sameLine" to FindCharCommandType.FindCharNext('j', FindCharFlags(sameLine = true)),
        "\$FindCharNext:j:anyCase,anyCase" to FindCharCommandType.FindCharNext('j', FindCharFlags(anyCase = true)),
        "\$FindCharEnterNext" to FindCharCommandType.FindCharEnterNext(FindCharFlags()),
        "\$FindCharEnterPrev:sameLine,anyCase" to
            FindCharCommandType.FindCharEnterPrev(FindCharFlags(sameLine = true, anyCase = true)),
        "\$FindCharExit" to FindCharCommandType.FindCharExit,
        "\$FindCharReplay" to FindCharCommandType.FindCharReplay,
    ))

    // Including targets a Key would reject.
    @Test fun `FindChar targets are any one character or an escape`() = assertParses(listOf(
        "\$FindCharNext:\$colon" to FindCharCommandType.FindCharNext(':', FindCharFlags()),
        "\$FindCharNext:\$tab" to FindCharCommandType.FindCharNext('\t', FindCharFlags()),
        "\$FindCharNext:\$newline" to FindCharCommandType.FindCharNext('\n', FindCharFlags()),
        "\$FindCharNext:\$space" to FindCharCommandType.FindCharNext(' ', FindCharFlags()),
        "\$FindCharNext:J" to FindCharCommandType.FindCharNext('J', FindCharFlags()),
        "\$FindCharNext:*" to FindCharCommandType.FindCharNext('*', FindCharFlags()),
        "\$FindCharNext:é" to FindCharCommandType.FindCharNext('é', FindCharFlags()),
    ))

    @Test fun `malformed FindChar values throw`() = assertFails(listOf(
        "\$FindCharNext:",                    // missing char
        "\$FindCharNext:ja",                  // more than one code unit
        "\$FindCharNext:😀",                   // emoji: surrogate pair
        "\$FindCharNext:\$bogus",             // unknown $-token
        "\$FindCharNext:j:nope",              // unknown flag
        "\$FindCharNext:j:sameLine anyCase",  // whitespace between flags
        "\$FindCharNext:j: sameLine",         // whitespace before a flag
        "\$FindCharNext:j:sameLine ",         // whitespace after a flag
        "\$FindCharNext:j:sameLine, anyCase", // whitespace after the comma
        "\$FindCharEnterNext:nope",           // unknown flag on the arming form
    ))

    // "Copy" checks the lookup requires the "$".
    @Test fun `text that names no command inserts itself`() = assertParses(listOf(
        "a" to ImeCommandType.Insert("a"),
        " " to ImeCommandType.Insert(" "),
        "\$Coppy" to ImeCommandType.Insert("\$Coppy"),
        "\$Copy:x" to ImeCommandType.Insert("\$Copy:x"),
        "\$Key" to ImeCommandType.Insert("\$Key"),
        "Copy" to ImeCommandType.Insert("Copy"),
        "\$5" to ImeCommandType.Insert("\$5"),
    ))
}
