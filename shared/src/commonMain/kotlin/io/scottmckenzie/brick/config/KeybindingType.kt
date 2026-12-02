package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.gesture.RepeatType

// [repeat] is null when the path does not repeat.
data class KeybindingType(val label: String, val action: BrickCommandOrSequenceType, val repeat: RepeatType?)
