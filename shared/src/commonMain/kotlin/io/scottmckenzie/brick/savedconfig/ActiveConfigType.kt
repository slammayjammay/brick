package io.scottmckenzie.brick.savedconfig

sealed interface ActiveConfigType {
    data object Default : ActiveConfigType
    data class Saved(val name: String) : ActiveConfigType
}
