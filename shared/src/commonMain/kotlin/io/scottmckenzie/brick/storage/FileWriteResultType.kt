package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileWriteResultType {
    data object Success : FileWriteResultType
    data class Failed(val message: DisplayText) : FileWriteResultType
}
