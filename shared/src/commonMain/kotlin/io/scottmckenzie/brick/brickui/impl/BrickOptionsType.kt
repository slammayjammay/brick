package io.scottmckenzie.brick.brickui.impl

import io.scottmckenzie.brick.config.KeybindingType

internal data class BrickOptionsType(
    val center: KeybindingType?,
    val up: KeybindingType?,
    val right: KeybindingType?,
    val down: KeybindingType?,
    val left: KeybindingType?,
)
