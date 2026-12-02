package io.scottmckenzie.brick.companion.impl

import io.scottmckenzie.brick.localization.DisplayText

// [message] is the text to show the user. A success may have none.
// [problems] are separate failures that happened along the way.
internal sealed interface ActionResultType {
    val message: DisplayText?
    val problems: List<DisplayText>

    // Everything to show the user, [message] first.
    val messages: List<DisplayText> get() = listOfNotNull(message) + problems

    data class Succeeded(
        override val message: DisplayText? = null,
        override val problems: List<DisplayText> = emptyList(),
    ) : ActionResultType

    data class Failed(
        override val message: DisplayText,
        override val problems: List<DisplayText> = emptyList(),
    ) : ActionResultType
}
