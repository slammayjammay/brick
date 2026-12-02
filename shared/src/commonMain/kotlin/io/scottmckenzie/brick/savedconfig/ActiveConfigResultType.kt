package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ActiveConfigResultType {
    data class Found(val active: ActiveConfigType, val text: String) : ActiveConfigResultType
    data class Failed(val message: DisplayText) : ActiveConfigResultType
}
