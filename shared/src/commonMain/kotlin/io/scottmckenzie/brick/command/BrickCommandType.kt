package io.scottmckenzie.brick.command

// What a key binding or rule runs: one command, or a sequence of them.
sealed interface BrickCommandOrSequenceType

sealed interface BrickCommandType : BrickCommandOrSequenceType

data class BrickCommandSequenceType(val commands: List<BrickCommandType>) : BrickCommandOrSequenceType
