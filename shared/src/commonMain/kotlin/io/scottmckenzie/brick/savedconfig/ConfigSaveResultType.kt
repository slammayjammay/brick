package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigSaveResultType {
    data class Saved(val name: String) : ConfigSaveResultType
    data class Failed(val message: DisplayText) : ConfigSaveResultType
}
