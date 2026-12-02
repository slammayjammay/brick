package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType

// The core's answer to a GestureEventType.
sealed interface KeyInputResultType {
    // A bound action was chosen. The caller decides what to do with it.
    data class Action(val command: BrickCommandOrSequenceType) : KeyInputResultType

    // The press ended having chosen nothing.
    data object Cancel : KeyInputResultType

    data object None : KeyInputResultType
}
