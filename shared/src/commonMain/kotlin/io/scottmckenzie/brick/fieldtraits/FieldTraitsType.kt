package io.scottmckenzie.brick.fieldtraits

enum class FieldKindType(val configName: String) {
    Text("text"),
    Email("email"),
    Url("url"),
    Integer("integer"),
    Decimal("decimal"),
    Phone("phone"),
    Unknown("unknown"),
}

enum class FieldEnterType(val configName: String) {
    Default("default"),
    Go("go"),
    Search("search"),
    Send("send"),
    Next("next"),
    Done("done"),
    Unknown("unknown"),
}

enum class FieldCapitalizationType(val configName: String) {
    None("none"),
    Sentences("sentences"),
    Words("words"),
    Characters("characters"),
    Unknown("unknown"),
}

enum class FieldLinesType(val configName: String) {
    Single("single"),
    Multi("multi"),
    Unknown("unknown"),
}

enum class FieldVisibilityType(val configName: String) {
    Visible("visible"),
    Hidden("hidden"),
    Unknown("unknown"),
}

enum class FieldPlatformExtraType(val configName: String) {
    AndroidDatetime("android_datetime"),
    AndroidDate("android_date"),
    AndroidTime("android_time"),
    AndroidImeMultiline("android_ime_multiline"),
    AndroidNoEnterAction("android_no_enter_action"),
    AndroidPrevious("android_previous"),
    WebPrevious("web_previous"),
}

// A field, as its editor describes it.
data class FieldTraitsType(
    val kind: FieldKindType,
    val enter: FieldEnterType,
    val capitalization: FieldCapitalizationType,
    val lines: FieldLinesType,
    val visibility: FieldVisibilityType,
    val platformExtras: Set<FieldPlatformExtraType>,
) {
    val hidesText: Boolean
        get() = visibility != FieldVisibilityType.Visible

    companion object {
        // A plain multi-line text field.
        val Plain = FieldTraitsType(
            kind = FieldKindType.Text,
            enter = FieldEnterType.Default,
            capitalization = FieldCapitalizationType.None,
            lines = FieldLinesType.Multi,
            visibility = FieldVisibilityType.Visible,
            platformExtras = emptySet(),
        )
    }
}
