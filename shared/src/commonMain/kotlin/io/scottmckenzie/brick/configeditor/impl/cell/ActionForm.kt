package io.scottmckenzie.brick.configeditor.impl.cell

import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.configeditor.impl.FormNumbers
import io.scottmckenzie.brick.configeditor.impl.command.CommandRows
import io.scottmckenzie.brick.localization.Strings

// What the action screen holds for one gesture binding: its label, its
// repeat boxes, and its command text rows.
internal data class ActionForm(
    val label: String = "",
    val repeatEnabled: Boolean = false,
    val repeatDelay: String = "",
    val repeatRate: String = "",
    val commands: List<String> = emptyList(),
) {
    // The binding the form describes. A blank repeat box means the layout's
    // default. Throws when a box or a command row does not parse.
    fun toBinding(): PartialKeybindingType {
        val action = CommandRows.toAction(commands)
        val repeat = if (repeatEnabled) {
            PartialRepeatType(
                delayMs = FormNumbers.optionalWholeNumber(repeatDelay, Strings.editor_field_repeat_delay),
                rateMs = FormNumbers.optionalWholeNumber(repeatRate, Strings.editor_field_repeat_rate),
            )
        } else {
            null
        }
        return PartialKeybindingType(label, action, repeat)
    }

    companion object {
        // [binding] as a form, or an empty form for a new binding.
        fun of(binding: PartialKeybindingType?): ActionForm = ActionForm(
            label = binding?.label ?: "",
            repeatEnabled = binding?.repeat != null,
            repeatDelay = binding?.repeat?.delayMs?.toString() ?: "",
            repeatRate = binding?.repeat?.rateMs?.toString() ?: "",
            commands = CommandRows.of(binding?.action),
        )
    }
}
