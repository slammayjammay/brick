package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings

// Reads the number boxes on the editor's screens. A number box only asks the
// soft keyboard for digits, and this app's own keyboard can type anything, so
// text that is not a number fails with a message naming the box.
internal object FormNumbers {
    fun wholeNumber(text: String, field: String): Long =
        text.toLongOrNull() ?: throw invalid(Strings.editor_whole_number_invalid, field, text)

    // Null for a blank box.
    fun optionalWholeNumber(text: String, field: String): Long? =
        text.takeIf { it.isNotBlank() }?.let { wholeNumber(it, field) }

    fun number(text: String, field: String): Float =
        text.toFloatOrNull() ?: throw invalid(Strings.editor_number_invalid, field, text)

    private fun invalid(message: String, field: String, text: String) =
        DisplayTextException(DisplayText.Resource(message, listOf(DisplayText.Resource(field), text)))
}
