package io.scottmckenzie.brick.localization

import io.scottmckenzie.brick.userlocale.LocaleStringType

// A translation, ready to show. [language] is a language tag, e.g. "de".
// [strings] are keyed by string resource name, pages included.
data class TranslationType(val language: String, val strings: Map<String, LocaleStringType>)
