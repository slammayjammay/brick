package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import kotlin.test.Test
import kotlin.test.assertEquals

class CommandRowsTest {

    @Test fun `no action has no rows`() {
        assertEquals(emptyList(), CommandRows.of(null))
    }

    @Test fun `a single command is one row`() {
        assertEquals(listOf("\$Backspace"), CommandRows.of(ImeCommandType.Backspace))
    }

    @Test fun `a sequence is one row per command in order`() {
        val sequence = BrickCommandSequenceType(listOf(ImeCommandType.Backspace, ImeCommandType.Enter))
        assertEquals(listOf("\$Backspace", "\$Enter"), CommandRows.of(sequence))
    }

    @Test fun `one row builds a single command`() {
        assertEquals(ImeCommandType.Backspace, CommandRows.toAction(listOf("\$Backspace")))
    }

    @Test fun `several rows build a sequence in order`() {
        assertEquals(
            BrickCommandSequenceType(listOf(ImeCommandType.Backspace, ImeCommandType.Enter)),
            CommandRows.toAction(listOf("\$Backspace", "\$Enter")),
        )
    }

    @Test fun `blank rows are ignored`() {
        assertEquals(ImeCommandType.Enter, CommandRows.toAction(listOf("", "\$Enter", "  ")))
    }

    @Test fun `blank rows between commands do not split the sequence`() {
        assertEquals(
            BrickCommandSequenceType(listOf(ImeCommandType.Backspace, ImeCommandType.Enter)),
            CommandRows.toAction(listOf("\$Backspace", "", "\$Enter")),
        )
    }

    @Test fun `no rows is an empty sequence`() {
        assertEquals(BrickCommandSequenceType(emptyList()), CommandRows.toAction(emptyList()))
    }

    @Test fun `only blank rows is an empty sequence`() {
        assertEquals(BrickCommandSequenceType(emptyList()), CommandRows.toAction(listOf("", " ")))
    }

    @Test fun `an empty sequence has no rows`() {
        assertEquals(emptyList(), CommandRows.of(BrickCommandSequenceType(emptyList())))
    }

    @Test fun `rows survive a round trip`() {
        val sequence = BrickCommandSequenceType(
            listOf(ImeCommandType.Insert("hi"), ImeCommandType.Backspace, ImeCommandType.Enter),
        )
        assertEquals(sequence, CommandRows.toAction(CommandRows.of(sequence)))
    }
}
