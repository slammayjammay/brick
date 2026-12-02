package io.scottmckenzie.brick.userlocale

sealed interface LocaleStringType {
    data class Text(val text: String) : LocaleStringType

    // Always holds [PluralCategory.OTHER].
    data class Plural(val forms: Map<PluralCategory, String>) : LocaleStringType
}
