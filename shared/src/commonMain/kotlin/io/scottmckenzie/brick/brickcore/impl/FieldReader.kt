package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.textfield.TextAndCursorsType
import io.scottmckenzie.brick.textfield.TextEditor

// Reads a target's whole field, for the features that need all of its text.
// Each feature decides for itself whether a password field may be read.
//
// Reads synchronously, on the thread the command was dispatched on. The read
// has to stay there: the host connection belongs to the main thread, and it is
// swapped out from under a background reader as soon as the focused field
// changes.
internal class FieldReader(
    private val notify: (DisplayText) -> Unit,
) {
    // Null when the read fails, after telling the user. The read can throw
    // instead of returning (Android raises TransactionTooLargeException for a
    // document past the ~1MB IPC limit), and an escaping throw would kill the
    // IME process.
    fun read(target: TextEditor): TextAndCursorsType? = try {
        target.getTextAndCursors()
    } catch (_: Exception) {
        notify(DisplayText.Resource(Strings.keyboard_notice_read_failed))
        null
    }
}
