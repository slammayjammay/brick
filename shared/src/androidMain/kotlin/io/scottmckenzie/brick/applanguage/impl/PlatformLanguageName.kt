package io.scottmckenzie.brick.applanguage.impl

import java.util.Locale

internal actual object PlatformLanguageName {
    actual fun of(tag: String): String? {
        val locale = Locale.forLanguageTag(tag)
        val name = locale.getDisplayName(locale)
        return if (name.isEmpty() || name == tag) null else name.replaceFirstChar { it.titlecase(locale) }
    }
}
