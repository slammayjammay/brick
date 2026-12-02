package io.scottmckenzie.brick.configeditor.impl

// A config editor screen picked from the dropdown.
internal sealed interface TopScreenType {
    data class Layout(val name: String) : TopScreenType
    data object Global : TopScreenType
    data object HostFieldRules : TopScreenType
}
