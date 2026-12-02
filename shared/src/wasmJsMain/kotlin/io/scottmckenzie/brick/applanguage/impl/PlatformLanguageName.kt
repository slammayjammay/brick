@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.applanguage.impl

import kotlin.js.ExperimentalWasmJsInterop

internal actual object PlatformLanguageName {
    actual fun of(tag: String): String? {
        val name = displayName(tag) ?: return null
        return if (name.isEmpty() || name == tag) null else name.replaceFirstChar { it.uppercase() }
    }
}

// Intl.DisplayNames throws on a malformed tag, so this returns null instead.
private fun displayName(tag: String): String? =
    js("(() => { try { return new Intl.DisplayNames([tag], { type: 'language' }).of(tag) ?? null; } catch (e) { return null; } })()")
