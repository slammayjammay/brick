package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.configtoml.ConfigToml

// Names the override a screen edits in its title.
internal object OrientationLabel {
    // Empty for no override.
    fun suffix(orientation: OrientationType?): String =
        orientation?.let { " (${ConfigToml.orientationKey(it)})" } ?: ""
}
