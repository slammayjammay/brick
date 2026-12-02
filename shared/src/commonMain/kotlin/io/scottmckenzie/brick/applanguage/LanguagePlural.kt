package io.scottmckenzie.brick.applanguage

import io.scottmckenzie.brick.userlocale.PluralCategory

expect object LanguagePlural {
    // The plural category the language [tag] uses for [count], or null when
    // the platform can't tell.
    fun category(tag: String, count: Int): PluralCategory?
}
