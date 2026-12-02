package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText

sealed interface DefaultConfigTextResultType {
    data class Found(val text: String) : DefaultConfigTextResultType
    data class Failed(val message: DisplayText) : DefaultConfigTextResultType
}
