package io.scottmckenzie.brick.fieldtraits

// Picks which of [rules] fits a field. [filterOf] gives each rule's filter.
class FieldTraitsMatcher<T>(
    private val rules: List<T>,
    private val filterOf: (T) -> FieldTraitsFilterType,
) {
    fun match(field: FieldTraitsType): T? =
        rules.filter { filterOf(it).matches(field) }.maxByOrNull { filterOf(it).specificity }

    private fun FieldTraitsFilterType.matches(field: FieldTraitsType): Boolean =
        (kind == null || kind == field.kind) &&
            (enter == null || enter == field.enter) &&
            (capitalization == null || capitalization == field.capitalization) &&
            (lines == null || lines == field.lines) &&
            (visibility == null || visibility == field.visibility) &&
            field.platformExtras.containsAll(platformExtras)

    // How many requirements the filter places on a field. Each platform extra
    // counts as one.
    private val FieldTraitsFilterType.specificity: Int
        get() = listOfNotNull(kind, enter, capitalization, lines, visibility).size + platformExtras.size
}
