package io.scottmckenzie.brick.brickui

import io.scottmckenzie.brick.buffer.BufferColorsType
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.uitextdisplay.TextDisplayColorsType

// A keyboard theme's colors as Compose colors, for the widgets that draw with
// them.
internal object KeyboardThemeColors {
    fun textDisplay(theme: LayoutThemeType) = TextDisplayColorsType(
        text = theme.keyFg.toCompose(),
        background = theme.keyBg.toCompose(),
        cursor = theme.bufferCursor.toCompose(),
        goalpost = theme.bufferGoalpost.toCompose(),
        goalpostEnds = theme.bufferGoalpostEnds.toCompose(),
        highlight = theme.bufferHighlight.toCompose(),
    )

    fun buffer(theme: LayoutThemeType) = BufferColorsType(
        display = textDisplay(theme),
        unfocusedScrim = theme.bufferUnfocusedScrim.toCompose(),
    )
}
