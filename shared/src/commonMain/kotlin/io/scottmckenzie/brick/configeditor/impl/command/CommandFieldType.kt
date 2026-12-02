package io.scottmckenzie.brick.configeditor.impl.command


// One input in the add-command dialog: a label, and whatever else that kind
// of input needs to render and validate itself.
internal sealed interface CommandFieldType {
    val key: String
    val label: String

    // The value this field starts with when its command is first selected.
    fun initialValue(): CommandFieldValueType

    // Whether [value] is good enough to save. Gates the dialog's Save button;
    // building the command can still fail for a value that passes, such as
    // text that is not a whole number.
    fun isSatisfiedBy(value: CommandFieldValueType): Boolean

    data class StringField(
        override val key: String,
        override val label: String,
        val placeholder: String,
        val required: Boolean,
        val prefill: String = "",
    ) : CommandFieldType {
        override fun initialValue() = CommandFieldValueType.StringValue(prefill)

        override fun isSatisfiedBy(value: CommandFieldValueType) =
            !required || (value as CommandFieldValueType.StringValue).text.isNotBlank()
    }

    // Same shape as StringField -- the live value is still raw text -- but
    // rendered with a numeric keyboard and parsed as a whole number when the
    // command is built.
    data class NumberField(
        override val key: String,
        override val label: String,
        val placeholder: String,
        val required: Boolean,
        val prefill: String = "",
    ) : CommandFieldType {
        override fun initialValue() = CommandFieldValueType.StringValue(prefill)

        override fun isSatisfiedBy(value: CommandFieldValueType) =
            !required || (value as CommandFieldValueType.StringValue).text.isNotBlank()
    }

    // Exactly one of [options], required. "None" is never offered: every
    // command with a choice field needs a real value to be valid.
    data class ChoiceField(
        override val key: String,
        override val label: String,
        val options: List<String>,
    ) : CommandFieldType {
        override fun initialValue() = CommandFieldValueType.ChoiceValue(null)

        override fun isSatisfiedBy(value: CommandFieldValueType) =
            (value as CommandFieldValueType.ChoiceValue).selected != null
    }

    // Any number of [options], including zero.
    data class MultiChoiceField(
        override val key: String,
        override val label: String,
        val options: List<String>,
    ) : CommandFieldType {
        override fun initialValue() = CommandFieldValueType.MultiChoiceValue(emptySet())

        override fun isSatisfiedBy(value: CommandFieldValueType) = true
    }

    // A MultiChoiceField gated by a switch. Off means the field has no value
    // at all (null); on means exactly the checked set, which may be empty.
    data class GatedMultiChoiceField(
        override val key: String,
        override val label: String,
        val toggleLabel: String,
        val options: List<String>,
    ) : CommandFieldType {
        override fun initialValue() = CommandFieldValueType.GatedMultiChoiceValue(null)

        override fun isSatisfiedBy(value: CommandFieldValueType) = true
    }
}
