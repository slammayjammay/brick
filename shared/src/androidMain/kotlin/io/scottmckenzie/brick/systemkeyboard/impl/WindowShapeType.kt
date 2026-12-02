package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.GeometryType

// Everything the keyboard window's insets depend on.
internal data class WindowShapeType(
    val geometry: GeometryType,
    val displayMode: DisplayModeType,
)
