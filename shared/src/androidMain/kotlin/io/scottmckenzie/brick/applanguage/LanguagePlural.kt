package io.scottmckenzie.brick.applanguage

import android.icu.text.PluralRules
import android.icu.util.ULocale
import io.scottmckenzie.brick.userlocale.PluralCategory

actual object LanguagePlural {
    actual fun category(tag: String, count: Int): PluralCategory? {
        val keyword = PluralRules.forLocale(ULocale.forLanguageTag(tag)).select(count.toDouble())
        return PluralCategory.entries.find { it.name.lowercase() == keyword }
    }
}
