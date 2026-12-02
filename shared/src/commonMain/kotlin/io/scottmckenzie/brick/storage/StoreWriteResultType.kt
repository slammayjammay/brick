package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface StoreWriteResultType {
    data object Success : StoreWriteResultType
    data class Failed(val message: DisplayText) : StoreWriteResultType
}
