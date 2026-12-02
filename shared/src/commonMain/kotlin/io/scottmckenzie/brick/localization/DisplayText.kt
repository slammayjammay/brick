package io.scottmckenzie.brick.localization

// Text to show the user. A string resource is named by its key and stays
// unresolved until it is shown, in whatever language is active then.
sealed interface DisplayText {
    // Text shown as is.
    data class Plain(val text: String) : DisplayText

    // An arg that is itself a DisplayText is shown as its text.
    data class Resource(val key: String, val args: List<Any> = emptyList()) : DisplayText

    // A plural string resource whose form is picked by [count].
    data class Plural(val key: String, val count: Int, val args: List<Any> = emptyList()) : DisplayText
}
