package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.command.impl.CommandFormats
import io.scottmckenzie.brick.command.impl.KeyValues
import io.scottmckenzie.brick.key.KeyType


object CommandText {
    fun isCommand(text: String): Boolean = CommandFormats.match(text) != null

    // Text that names no command inserts itself. Throws CommandTextException
    // when the text names a command but its values are malformed.
    fun parse(text: String): BrickCommandType {
        val (format, values) = CommandFormats.match(text) ?: return ImeCommandType.Insert(text)
        return format.read(values)
    }

    fun emit(command: BrickCommandType): String =
        // Text that would read back as a command goes through the Insert format.
        if (command is ImeCommandType.Insert && !isCommand(command.text)) command.text
        else CommandFormats.write(command)

    // Always the full "$Name:values" form, even for a plain Insert.
    fun emitFull(command: BrickCommandType): String = CommandFormats.write(command)

    // Each argument of [command] with the value it holds, as a person would
    // read it. Arguments left out of the text form, such as a default, are
    // included.
    fun arguments(command: BrickCommandType): List<CommandArgumentType> = CommandFormats.arguments(command)

    // A key name as a command writes it: a character key as its own
    // character, a named key or a modifier by name.
    fun parseKeyName(text: String): KeyType = KeyValues.readKey(text)
}
