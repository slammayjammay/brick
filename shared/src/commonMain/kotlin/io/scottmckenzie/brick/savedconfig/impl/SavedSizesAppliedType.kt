package io.scottmckenzie.brick.savedconfig.impl

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.localization.DisplayText

// [notice] says some saved sizes could not be read and were left out.
internal data class SavedSizesAppliedType(val config: ConfigType, val notice: DisplayText?)
