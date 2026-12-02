package io.scottmckenzie.brick.configeditor.impl.hostfield

import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.configeditor.impl.command.CommandRows
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType

// What the host field rule screen holds: the rule's name, its filter, and its
// command text rows.
internal data class HostFieldRuleForm(
    val name: String = "",
    val filter: FieldTraitsFilterType = FieldTraitsFilterType(),
    val commands: List<String> = emptyList(),
) {
    // Whether the form is filled enough to try applying.
    val canApply: Boolean get() = name.isNotBlank()

    // The rule the form describes. Throws when a command row does not parse.
    fun toRule(): HostFieldRuleType = HostFieldRuleType(name, filter, CommandRows.toAction(commands))

    companion object {
        // [rule] as a form, or an empty form for a new rule.
        fun of(rule: HostFieldRuleType?): HostFieldRuleForm =
            rule?.let { HostFieldRuleForm(it.name, it.filter, CommandRows.of(it.command)) } ?: HostFieldRuleForm()
    }
}
