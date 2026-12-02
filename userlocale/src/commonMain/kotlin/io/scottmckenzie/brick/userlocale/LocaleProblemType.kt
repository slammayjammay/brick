package io.scottmckenzie.brick.userlocale

// A problem in a locale file. [line] counts from 1. The entry it names is left
// out of the file that was read.
sealed interface LocaleProblemType {
    val line: Int

    data class EmptyKey(override val line: Int) : LocaleProblemType

    data class DuplicateKey(override val line: Int, val key: String) : LocaleProblemType

    data class DuplicatePluralForm(override val line: Int, val key: String, val category: PluralCategory) : LocaleProblemType

    data class PluralWithoutOther(override val line: Int, val key: String) : LocaleProblemType
}
