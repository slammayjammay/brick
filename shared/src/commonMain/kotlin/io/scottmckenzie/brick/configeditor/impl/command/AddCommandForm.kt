package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.CommandText

// What the add-command dialog holds: the command picked and the value in each
// of its fields.
internal data class AddCommandForm(val name: CommandNameType, val values: Map<String, CommandFieldValueType>) {
    val fields: List<CommandFieldType> get() = CommandCatalog.spec(name).fields

    // Whether every field is good enough to try saving.
    val canSave: Boolean get() = fields.all { it.isSatisfiedBy(values.getValue(it.key)) }

    fun withValue(key: String, value: CommandFieldValueType): AddCommandForm = copy(values = values + (key to value))

    // The command as a text row. Throws when a field does not make a valid
    // command.
    fun commandText(): String = CommandText.emit(CommandCatalog.spec(name).build(values))

    companion object {
        // [name] with every field at its starting value.
        fun of(name: CommandNameType): AddCommandForm =
            AddCommandForm(name, CommandCatalog.spec(name).fields.associate { it.key to it.initialValue() })
    }
}
