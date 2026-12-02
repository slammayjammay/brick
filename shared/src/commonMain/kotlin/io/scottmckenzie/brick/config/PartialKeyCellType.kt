package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.gesture.GestureType

data class PartialKeyCellType(
    val gestures: Map<GestureType, PartialKeybindingType> = emptyMap(),
    val label: String? = null,
    val name: String? = null,
) {
    val isBlank: Boolean get() = gestures.isEmpty() && label == null && name == null
}
