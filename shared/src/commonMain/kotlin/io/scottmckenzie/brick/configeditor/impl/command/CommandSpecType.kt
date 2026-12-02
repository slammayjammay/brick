package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.BrickCommandType

// One command's add-command dialog: the fields to show, in order, and how to
// turn whatever the user put into them into the real command object.
internal data class CommandSpecType(
    val fields: List<CommandFieldType>,
    val build: (Map<String, CommandFieldValueType>) -> BrickCommandType,
)
