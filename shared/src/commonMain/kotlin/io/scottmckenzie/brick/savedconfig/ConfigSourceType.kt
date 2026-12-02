package io.scottmckenzie.brick.savedconfig

// Which config a loaded config came from.
sealed interface ConfigSourceType {
    data object Default : ConfigSourceType
    data object Preview : ConfigSourceType
    data class Saved(val name: String) : ConfigSourceType
}
