package io.scottmckenzie.brick.uitextdisplay.impl

import io.scottmckenzie.brick.textfield.GridPointType

internal data class DisplayDragType(
    // Where the moving caret stays on screen, relative to scroll.
    val spot: GridPointType,
    // The offset of the end that stays put. Null when there is one caret.
    val fixed: Int?,
    // Whether the moving caret is the selection's anchor.
    val movesAnchor: Boolean,
)
