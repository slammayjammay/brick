package io.scottmckenzie.brick.buffer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.TextUnit
import io.scottmckenzie.brick.uitextdisplay.TextFieldDisplayUI
import io.scottmckenzie.brick.uitextdisplay.rememberTextFieldDisplayState

// Draws [buffer] in [colors], filling its box, under a scrim unless it is
// focused. With [touch] a drag or a tap asks [onSelect] to move the
// selection's active end, or its anchor when the buffer says so. The view
// never changes the buffer's selection itself.
@Composable
fun BufferViewUI(
    buffer: Buffer,
    colors: BufferColorsType,
    fontSize: TextUnit,
    onSelect: (anchor: Int, active: Int) -> Unit,
    modifier: Modifier = Modifier,
    touch: Boolean = false,
) {
    val scrimmed = modifier.drawWithContent {
        drawContent()
        if (!buffer.focused) drawRect(colors.unfocusedScrim)
    }

    TextFieldDisplayUI(
        state = rememberTextFieldDisplayState(
            buffer.text,
            clampToText = false,
            initialZoom = buffer.zoom,
            onZoomChange = { buffer.zoom = it },
            viewport = buffer.viewport,
            onSelect = onSelect,
        ),
        colors = colors.display,
        modifier = scrimmed,
        fontSize = fontSize,
        touch = touch,
        movesAnchor = buffer.movesAnchor,
        blink = buffer.focused,
    )
}
