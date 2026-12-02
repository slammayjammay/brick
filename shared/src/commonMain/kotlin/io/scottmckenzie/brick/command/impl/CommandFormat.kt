package io.scottmckenzie.brick.command.impl

import io.scottmckenzie.brick.command.CommandArgumentType
import io.scottmckenzie.brick.command.BrickCommandType

// What may follow a command's name after a colon.
internal enum class CommandInputType { None, Required, Optional }

// The two directions one command's values travel between text and a command
// object, and how the command lists its arguments. Typed to exactly one
// command type, so [write] can only ever be handed the command this format
// describes.
//
// The constructor is private, so every format comes from one of the three
// factories below. Each one fixes the input together with the read and write
// shapes that belong to it, so the two cannot disagree.
internal class CommandFormat<T : BrickCommandType> private constructor(
    val input: CommandInputType,
    private val readValues: (String?) -> T,
    private val writeValues: (T) -> String?,
    private val listArguments: (T) -> List<CommandArgumentType>,
) {
    // [values] is null for a None input, the text after "$Name:" for a
    // Required one, and either for an Optional one. Throws on a malformed
    // value.
    fun read(values: String?): T = readValues(values)

    // Null means the command has no values, so no colon is written; an empty
    // string means the values themselves are empty, so the colon still is.
    fun write(command: T): String? = writeValues(command)

    // The command's arguments with the values it holds, defaults included.
    fun arguments(command: T): List<CommandArgumentType> = listArguments(command)

    companion object {
        // A command that takes no values: one object, and nothing to read or
        // write past the name.
        fun <T : BrickCommandType> noValues(command: T) =
            CommandFormat<T>(CommandInputType.None, { command }, { null }, { emptyList() })

        // A command that requires values. [read] is handed the text after the
        // name's colon. [write] cannot return null, because a required-values
        // command always writes its colon, even when the values it writes are
        // empty. [arguments] lists the command's arguments for display.
        fun <T : BrickCommandType> requiredValues(
            read: (String) -> T,
            write: (T) -> String,
            arguments: (T) -> List<CommandArgumentType>,
        ) = CommandFormat<T>(
            CommandInputType.Required,
            { values -> read(checkNotNull(values) { "required values missing" }) },
            write,
            arguments,
        )

        // A command whose values are optional. [read] gets null for the bare
        // "$Name" form and the text after the colon otherwise; [write] returns
        // null when there are no values, which is what leaves the colon off.
        // [arguments] lists the command's arguments for display.
        fun <T : BrickCommandType> optionalValues(
            read: (String?) -> T,
            write: (T) -> String?,
            arguments: (T) -> List<CommandArgumentType>,
        ) = CommandFormat<T>(CommandInputType.Optional, read, write, arguments)
    }
}
