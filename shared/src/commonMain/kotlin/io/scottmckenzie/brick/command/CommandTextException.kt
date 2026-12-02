package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException

// Text that names a command but cannot be read as one.
class CommandTextException(text: DisplayText, cause: Throwable? = null) : DisplayTextException(text, cause)
