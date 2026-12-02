package io.scottmckenzie.brick.configeditor.impl.command

// The value in one CommandFieldType while the add-command dialog is open.
internal sealed interface CommandFieldValueType {
    data class StringValue(val text: String) : CommandFieldValueType
    data class ChoiceValue(val selected: String?) : CommandFieldValueType
    data class MultiChoiceValue(val selected: Set<String>) : CommandFieldValueType
    data class GatedMultiChoiceValue(val selected: Set<String>?) : CommandFieldValueType
}
