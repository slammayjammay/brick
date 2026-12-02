package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigParseResultType {
    data class Parsed(val config: PartialConfigType) : ConfigParseResultType
    data class Failed(val message: DisplayText) : ConfigParseResultType
}
