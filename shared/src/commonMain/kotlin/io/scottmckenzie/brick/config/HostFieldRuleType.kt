package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType

// One named rule from [config.on_host_field_detect].
data class HostFieldRuleType(
    val name: String,
    val filter: FieldTraitsFilterType,
    val command: BrickCommandOrSequenceType,
)
