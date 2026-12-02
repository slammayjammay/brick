package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.localization.DisplayText

sealed interface ConfigLoadResultType {
    // [notices] are problems the load worked around, such as falling back to
    // the default config, for the user to see.
    data class Loaded(
        val config: ConfigType,
        val source: ConfigSourceType,
        val notices: List<DisplayText>,
    ) : ConfigLoadResultType
    data class Failed(val message: DisplayText) : ConfigLoadResultType
}
