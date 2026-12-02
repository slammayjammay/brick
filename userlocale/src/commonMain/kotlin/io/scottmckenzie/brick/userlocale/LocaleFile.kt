package io.scottmckenzie.brick.userlocale

// One language's text. [language] is a language tag, e.g. "es" or "pt-BR", and
// null when the file has none. [pages] are keyed by their path, e.g.
// "tutorial/intro.md". [examples] show translators how a key's text reads once
// filled in, keyed like [strings] and [pages].
data class LocaleFile(
    val language: String?,
    val strings: Map<String, LocaleStringType>,
    val pages: Map<String, String>,
    val examples: Map<String, String> = emptyMap(),
)
