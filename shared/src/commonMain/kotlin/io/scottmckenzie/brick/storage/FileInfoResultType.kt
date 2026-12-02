package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileInfoResultType {
    data class Found(val info: FileInfoType) : FileInfoResultType
    data object Missing : FileInfoResultType
    data class Failed(val message: DisplayText) : FileInfoResultType
}
