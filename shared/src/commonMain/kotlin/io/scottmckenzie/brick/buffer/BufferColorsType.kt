package io.scottmckenzie.brick.buffer

import androidx.compose.ui.graphics.Color
import io.scottmckenzie.brick.uitextdisplay.TextDisplayColorsType

data class BufferColorsType(
    val display: TextDisplayColorsType,
    // Drawn over the view while the buffer is not focused.
    val unfocusedScrim: Color,
)
