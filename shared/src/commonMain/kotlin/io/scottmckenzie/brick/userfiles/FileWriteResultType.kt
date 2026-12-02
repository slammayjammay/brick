package io.scottmckenzie.brick.userfiles

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileWriteResultType {
    data object Written : FileWriteResultType

    // The user backed out of saving, so nothing was written.
    data object Cancelled : FileWriteResultType
    data class Failed(val message: DisplayText) : FileWriteResultType
}
