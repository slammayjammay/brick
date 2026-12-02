package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigReadResultType {
    data class Found(val text: String) : ConfigReadResultType
    data object Missing : ConfigReadResultType
    data class Failed(val message: DisplayText) : ConfigReadResultType
}
