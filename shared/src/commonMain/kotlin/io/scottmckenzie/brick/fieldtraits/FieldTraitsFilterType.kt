package io.scottmckenzie.brick.fieldtraits

// Requirements a field's traits must meet. A null trait, or an empty
// platformExtras, places no requirement on the field.
data class FieldTraitsFilterType(
    val kind: FieldKindType? = null,
    val enter: FieldEnterType? = null,
    val capitalization: FieldCapitalizationType? = null,
    val lines: FieldLinesType? = null,
    val visibility: FieldVisibilityType? = null,
    val platformExtras: Set<FieldPlatformExtraType> = emptySet(),
)
