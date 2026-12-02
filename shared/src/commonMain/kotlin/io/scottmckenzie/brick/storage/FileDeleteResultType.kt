package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileDeleteResultType {
    data object Deleted : FileDeleteResultType
    data object Missing : FileDeleteResultType
    data class Failed(val message: DisplayText) : FileDeleteResultType
}
