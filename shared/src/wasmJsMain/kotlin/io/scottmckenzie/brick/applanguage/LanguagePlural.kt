@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.applanguage

import io.scottmckenzie.brick.userlocale.PluralCategory
import kotlin.js.ExperimentalWasmJsInterop

actual object LanguagePlural {
    actual fun category(tag: String, count: Int): PluralCategory? {
        val keyword = pluralKeyword(tag, count) ?: return null
        return PluralCategory.entries.find { it.name.lowercase() == keyword }
    }
}

// Intl.PluralRules throws on a malformed tag, so this returns null instead.
private fun pluralKeyword(tag: String, count: Int): String? =
    js("(() => { try { return new Intl.PluralRules(tag).select(count); } catch (e) { return null; } })()")
