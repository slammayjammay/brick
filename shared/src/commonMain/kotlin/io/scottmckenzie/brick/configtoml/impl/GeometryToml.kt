package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PartialGeometryType

internal object GeometryToml {
    val FIELDS = TomlFields(PartialGeometryType(), listOf(
        TomlField.float("left", { it.left }) { g, v -> g.copy(left = v) },
        TomlField.float("lift", { it.lift }) { g, v -> g.copy(lift = v) },
        TomlField.float("width", { it.width }) { g, v -> g.copy(width = v) },
        TomlField.float("height", { it.height }) { g, v -> g.copy(height = v) },
    ))
}
