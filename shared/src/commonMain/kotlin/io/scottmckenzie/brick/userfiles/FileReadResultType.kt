package io.scottmckenzie.brick.userfiles

import io.scottmckenzie.brick.localization.DisplayText

sealed interface FileReadResultType {
    data class Read(val file: PickedText) : FileReadResultType
    data class TooLarge(val maxBytes: Int) : FileReadResultType
    data class Failed(val message: DisplayText) : FileReadResultType
}
