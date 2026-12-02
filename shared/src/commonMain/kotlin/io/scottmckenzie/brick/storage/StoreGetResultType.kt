package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

sealed interface StoreGetResultType {
    data class Found(val value: String) : StoreGetResultType
    data object Missing : StoreGetResultType
    data class Failed(val message: DisplayText) : StoreGetResultType
}
