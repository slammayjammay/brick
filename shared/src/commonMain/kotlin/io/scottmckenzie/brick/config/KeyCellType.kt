package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.gesture.GestureType

data class KeyCellType(
    val gestures: Map<GestureType, KeybindingType> = emptyMap(),
    val label: String? = null,
)
