package io.scottmckenzie.brick.localization

// A failure whose [text] is shown to the user.
open class DisplayTextException(val text: DisplayText, cause: Throwable? = null) :
    IllegalArgumentException(text.toString(), cause)
