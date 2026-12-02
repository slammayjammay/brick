package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException

// TOML that cannot be read as a config.
internal class ConfigParseException(text: DisplayText, cause: Throwable? = null) : DisplayTextException(text, cause)
