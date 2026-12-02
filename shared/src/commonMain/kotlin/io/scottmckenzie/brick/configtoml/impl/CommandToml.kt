package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.CommandTextException
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.localization.Strings

// Commands as TOML strings.
internal object CommandToml {
    fun read(value: TomlValue): BrickCommandType = try {
        CommandText.parse(value.asText())
    } catch (e: CommandTextException) {
        value.fail(Strings.toml_command_invalid, e.text, cause = e)
    }

    fun readList(value: TomlValue): List<BrickCommandType> = value.asItems().map { read(it) }

    fun write(command: BrickCommandType): String = TomlWriter.string(CommandText.emit(command))

    fun writeList(commands: List<BrickCommandType>): String = TomlWriter.array(commands.map { write(it) })
}
