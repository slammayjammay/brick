package io.scottmckenzie.brick.applanguage.impl

internal expect object PlatformLanguageName {
    // Null when the platform has no name for [tag].
    fun of(tag: String): String?
}
