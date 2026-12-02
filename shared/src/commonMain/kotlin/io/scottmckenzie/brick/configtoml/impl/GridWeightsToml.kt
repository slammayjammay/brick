package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PartialGridWeightsType

internal object GridWeightsToml {
    val FIELDS = TomlFields(PartialGridWeightsType(), listOf(
        TomlField.floatList("rows", { it.rowWeights }) { w, v -> w.copy(rowWeights = v) },
        TomlField.floatList("cols", { it.colWeights }) { w, v -> w.copy(colWeights = v) },
    ))
}
