package io.scottmckenzie.brick.uitextdisplay

import androidx.compose.ui.graphics.Color

data class TextDisplayColorsType(
    val text: Color,
    val background: Color,
    // The caret, and the end of a range a drag leaves in place.
    val cursor: Color,
    // The end of a range a drag moves.
    val goalpost: Color,
    val goalpostEnds: Color,
    val highlight: Color,
)
