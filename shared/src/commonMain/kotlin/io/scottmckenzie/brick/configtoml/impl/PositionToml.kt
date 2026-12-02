package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.localization.Strings

// A position written as `position = [ left, top, right, bottom ]`.
internal object PositionToml {
    fun <T> field(get: (T) -> PositionType?, set: (T, PositionType) -> T) = TomlField(
        "position", get, set,
        { value ->
            val items = value.asItems()
            if (items.size != 4) value.fail(Strings.toml_position_size)
            val (left, top, right, bottom) = items.map { it.asDecimal().toFloat() }
            PositionType(left = left, top = top, right = right, bottom = bottom)
        },
        { TomlWriter.array(listOf(it.left, it.top, it.right, it.bottom).map { edge -> edge.toString() }) },
    )
}
