package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.localization.DisplayText

// What the system keyboard shows: a keyboard, or why there is none.
internal sealed interface SessionStateType {
    data class Ready(val keyboard: BrickKeyboard) : SessionStateType
    data class Failed(val message: DisplayText) : SessionStateType
}
