package io.scottmckenzie.brick.command

sealed interface FindCharCommandType : BrickCommandType {
    data class FindCharNext(val target: Char, val flags: FindCharFlags) : FindCharCommandType
    data class FindCharPrev(val target: Char, val flags: FindCharFlags) : FindCharCommandType

    // Carry a direction and flags but no char; the next dispatched command
    // supplies it.
    data class FindCharEnterNext(val flags: FindCharFlags) : FindCharCommandType
    data class FindCharEnterPrev(val flags: FindCharFlags) : FindCharCommandType
    data object FindCharExit : FindCharCommandType

    // Re-runs the last attempt from the current cursor.
    data object FindCharReplay : FindCharCommandType
}

data class FindCharFlags(val sameLine: Boolean = false, val anyCase: Boolean = false)
