package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PartialRepeatType

internal object RepeatToml {
    val FIELDS = TomlFields(PartialRepeatType(), listOf(
        TomlField.long("delay", { it.delayMs }) { r, v -> r.copy(delayMs = v) },
        TomlField.long("rate", { it.rateMs }) { r, v -> r.copy(rateMs = v) },
    ))
}
