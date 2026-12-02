package io.scottmckenzie.brick.configeditor

import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigEditResultType {
    data object Applied : ConfigEditResultType
    data class Rejected(val reason: DisplayText) : ConfigEditResultType
}
