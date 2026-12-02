package io.scottmckenzie.brick.applanguage

import io.scottmckenzie.brick.applanguage.impl.PlatformLanguageName

object LanguageName {
    // The language's name in that language, e.g. "Deutsch" for "de", or [tag]
    // itself when the platform has no name for it.
    fun of(tag: String): String = PlatformLanguageName.of(tag) ?: tag
}
