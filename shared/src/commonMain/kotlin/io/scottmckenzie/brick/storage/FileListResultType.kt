package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileListResultType {
    data class Found(val names: List<String>) : FileListResultType
    data class Failed(val message: DisplayText) : FileListResultType
}
