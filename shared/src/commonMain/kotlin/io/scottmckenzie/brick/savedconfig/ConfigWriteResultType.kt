package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigWriteResultType {
    data object Success : ConfigWriteResultType
    data class Failed(val message: DisplayText) : ConfigWriteResultType
}
