package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.gesture.GestureType

data class ActiveBrickType(
    val row: Int,
    val col: Int,
    val path: GestureType,
    val gestures: Map<GestureType, KeybindingType>,
)
