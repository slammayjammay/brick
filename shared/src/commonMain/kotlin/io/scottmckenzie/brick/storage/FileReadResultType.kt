package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileReadResultType {
    data class Found(val contents: String) : FileReadResultType
    data object Missing : FileReadResultType
    data class Failed(val message: DisplayText) : FileReadResultType
}
