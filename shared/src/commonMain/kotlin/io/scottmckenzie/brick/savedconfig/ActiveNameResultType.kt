package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ActiveNameResultType {
    data class Found(val active: ActiveConfigType) : ActiveNameResultType

    // The stored active config was invalid, so the default was selected.
    // [message] is for the user to see.
    data class ResetToDefault(val message: DisplayText) : ActiveNameResultType

    data class Failed(val message: DisplayText) : ActiveNameResultType
}
