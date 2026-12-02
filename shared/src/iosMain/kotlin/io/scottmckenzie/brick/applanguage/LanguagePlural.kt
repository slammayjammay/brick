package io.scottmckenzie.brick.applanguage

import io.scottmckenzie.brick.userlocale.PluralCategory

actual object LanguagePlural {
    actual fun category(tag: String, count: Int): PluralCategory? = null
}
