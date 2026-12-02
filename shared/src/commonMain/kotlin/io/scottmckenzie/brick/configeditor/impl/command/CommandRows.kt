package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType

// An action as the command text rows a screen shows, one command per row.
internal object CommandRows {
    // No action means no rows.
    fun of(action: BrickCommandOrSequenceType?): List<String> = when (action) {
        null -> emptyList()
        is BrickCommandSequenceType -> action.commands.map { CommandText.emit(it) }
        is BrickCommandType -> listOf(CommandText.emit(action))
    }

    // The action [rows] describe. Blank rows are ignored; one remaining row is
    // a single command, any other count is a sequence. Throws if a row does
    // not parse.
    fun toAction(rows: List<String>): BrickCommandOrSequenceType {
        val commands = rows.filter { it.isNotBlank() }.map { CommandText.parse(it) }
        return if (commands.size == 1) commands.first() else BrickCommandSequenceType(commands)
    }
}
