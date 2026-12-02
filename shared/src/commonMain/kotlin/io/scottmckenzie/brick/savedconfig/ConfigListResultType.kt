package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigListResultType {
    data class Found(val names: List<String>) : ConfigListResultType
    data class Failed(val message: DisplayText) : ConfigListResultType
}
