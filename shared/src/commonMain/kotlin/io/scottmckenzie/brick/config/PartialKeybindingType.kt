package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType

data class PartialKeybindingType(val label: String, val action: BrickCommandOrSequenceType, val repeat: PartialRepeatType? = null)
