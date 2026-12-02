package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The forms a binding takes under a gesture key, and the label each one gets.
class ConfigTomlBindingTest {

    private fun bindings(cell: String): Map<GestureType, PartialKeybindingType> =
        parseOrThrow("[layouts.test.cells.r0c0]\n$cell").layoutsByName["test"]!!.cells[0][0].gestures

    private fun center(value: String): PartialKeybindingType = bindings("center = $value")[emptyList()]!!

    @Test fun `text that is not a command labels itself`() {
        assertEquals(PartialKeybindingType("a", ImeCommandType.Insert("a")), center("\"a\""))
        assertEquals(PartialKeybindingType("\$Coppy", ImeCommandType.Insert("\$Coppy")), center("\"\$Coppy\""))
    }

    @Test fun `a command has no label`() {
        assertEquals(PartialKeybindingType("", ImeCommandType.Copy), center("\"\$Copy\""))
    }

    @Test fun `an inline table gives the label`() {
        assertEquals(
            PartialKeybindingType("space", ImeCommandType.Insert(" ")),
            center("{ command = \" \", label = \"space\" }"),
        )
        assertEquals(
            PartialKeybindingType(">", ImeCommandType.CursorMove(1)),
            center("{ command = \"\$CursorMove:1\", label = \">\" }"),
        )
    }

    @Test fun `an array is a sequence, bare or in an inline table`() {
        val sequence = BrickCommandSequenceType(listOf(ImeCommandType.SelectAllText, ImeCommandType.Backspace))
        assertEquals(PartialKeybindingType("", sequence), center("[\"\$SelectAllText\", \"\$Backspace\"]"))
        assertEquals(
            PartialKeybindingType("go", sequence),
            center("{ label = \"go\", command = [\"\$SelectAllText\", \"\$Backspace\"] }"),
        )
    }

    @Test fun `an empty array is a sequence with no commands, bare or in an inline table`() {
        val empty = BrickCommandSequenceType(emptyList())
        assertEquals(PartialKeybindingType("", empty), center("[]"))
        assertEquals(PartialKeybindingType("go", empty), center("{ label = \"go\", command = [] }"))
    }

    @Test fun `a binding with no commands survives writing and reading`() {
        val config = parseOrThrow("[layouts.test.cells.r0c0]\ncenter = []\n")
        assertEquals(config, parseOrThrow(ConfigToml.emit(config)))
    }

    @Test fun `each gesture key gets its own binding`() {
        val cell = bindings("center = \" \"\nup = \"\$SwitchLayout:upper:1\"\nup_left = \"\$SwitchLayout:upper\"")
        assertEquals(PartialKeybindingType(" ", ImeCommandType.Insert(" ")), cell[emptyList()])
        assertEquals(
            PartialKeybindingType("", ImeCommandType.SwitchLayout("upper", revertAfter = 1)),
            cell[listOf(DirectionType.Up)],
        )
        assertEquals(
            PartialKeybindingType("", ImeCommandType.SwitchLayout("upper", revertAfter = null)),
            cell[listOf(DirectionType.Up, DirectionType.Left)],
        )
    }

    @Test fun `a malformed command fails the parse naming its path`() {
        val e = assertFailsWith<IllegalArgumentException> { center("\"\$Key:zz\"") }
        assertEquals(true, e.message!!.startsWith("toml_command_invalid(layouts.test.cells.r0c0.center, "), "message was: " + e.message)
    }
}
