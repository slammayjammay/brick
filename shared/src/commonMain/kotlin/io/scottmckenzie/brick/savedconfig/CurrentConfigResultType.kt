package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface CurrentConfigResultType {
    data class Found(val source: ConfigSourceType, val text: String) : CurrentConfigResultType
    data class Failed(val message: DisplayText) : CurrentConfigResultType
}
