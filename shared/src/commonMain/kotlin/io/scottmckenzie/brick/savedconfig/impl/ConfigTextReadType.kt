package io.scottmckenzie.brick.savedconfig.impl

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.localization.DisplayText

internal sealed interface ConfigTextReadType {
    data class Read(val config: ConfigType) : ConfigTextReadType
    data class Failed(val message: DisplayText) : ConfigTextReadType
}
