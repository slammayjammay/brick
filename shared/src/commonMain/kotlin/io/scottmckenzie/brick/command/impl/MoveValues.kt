package io.scottmckenzie.brick.command.impl

import io.scottmckenzie.brick.command.CommandArgumentType
import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.CommandTextException
import io.scottmckenzie.brick.command.DEFAULT_MOVE_Y
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The values every cursor move and selection move command takes: an x, then
// an optional y.
internal object MoveValues {
    // [name] is the command being read, so an error says which one it came
    // from.
    fun read(name: CommandNameType, values: String): Pair<Int, Int> {
        val parts = values.split(":")
        val x = parts[0].toIntOrNull()
            ?: throw CommandTextException(DisplayText.Resource(Strings.command_move_x_invalid, listOf(name, values)))
        val y = parts.getOrNull(1)?.let {
            it.toIntOrNull()
                ?: throw CommandTextException(DisplayText.Resource(Strings.command_move_y_invalid, listOf(name, values)))
        } ?: DEFAULT_MOVE_Y
        return x to y
    }

    // The default y is left out, so each command has exactly one written form.
    fun write(x: Int, y: Int): String = if (y == DEFAULT_MOVE_Y) "$x" else "$x:$y"

    fun arguments(x: Int, y: Int): List<CommandArgumentType> =
        listOf(CommandArgumentType("x", "$x"), CommandArgumentType("y", "$y"))
}
