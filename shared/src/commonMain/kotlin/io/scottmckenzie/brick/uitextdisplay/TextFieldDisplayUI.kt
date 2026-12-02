package io.scottmckenzie.brick.uitextdisplay

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.textfield.GridPointType
import io.scottmckenzie.brick.textfield.TextViewport
import io.scottmckenzie.brick.uitextdisplay.impl.DefaultTextGridFontSize
import io.scottmckenzie.brick.uitextdisplay.impl.TextGridUI
import io.scottmckenzie.brick.uitextdisplay.impl.gridCellSize

private val TextFieldDisplayPadding = 4.dp

// How far one finger moves before it starts a drag.
private val TextFieldDisplayDragDistance = 8.dp

// [onSelect] is only called for touches, so a display without [touch] has no
// use for it. [initialZoom] is only read when the state is first made. The
// rows the display shows are kept in [viewport] while it is on screen.
@Composable
internal fun rememberTextFieldDisplayState(
    textField: TextFieldState,
    clampToText: Boolean = true,
    initialZoom: Float = 1f,
    onZoomChange: (zoom: Float) -> Unit = {},
    viewport: TextViewport? = null,
    onSelect: (anchor: Int, active: Int) -> Unit = { _, _ -> },
): TextFieldDisplayState {
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val state = remember(textField, clampToText, viewport) {
        TextFieldDisplayState(
            textField,
            clampToText,
            initialZoom,
            onZoomChange = { latestOnZoomChange(it) },
            viewport = viewport,
        ) { anchor, active -> latestOnSelect(anchor, active) }
    }
    DisposableEffect(state) { onDispose { state.onRemoved() } }
    return state
}


// Shows a text field's text, caret and selection. With [rows] the field is
// that many cells tall at [fontSize]; without, it fills its box. It follows
// the selection's end so it never leaves the screen.
//
// With [touch], it takes every touch. One finger drags the text under a caret
// that stays still, and on release the state's owner is asked to move the
// field's selection to where the caret was left. One finger lifted before it
// moves far enough to drag is a tap, however long it was held, and the owner is
// asked to move the caret to where it landed. The caret is the selection's
// active end, or its anchor with [movesAnchor]. Two fingers pan and pinch zoom
// the text without moving the selection, until every finger is up.
//
// The caret blinks unless [blink] is false, in which case it stays solid.
@Composable
internal fun TextFieldDisplayUI(
    state: TextFieldDisplayState,
    colors: TextDisplayColorsType,
    modifier: Modifier = Modifier,
    rows: Int? = null,
    fontSize: TextUnit = DefaultTextGridFontSize,
    touch: Boolean = false,
    movesAnchor: Boolean = false,
    blink: Boolean = true,
) {
    val density = LocalDensity.current
    val zoom = state.zoom
    val cell = with(density) { gridCellSize(fontSize) }
    var contentSize by remember { mutableStateOf<IntSize?>(null) }

    // Counted here rather than on size change, so a new font size recounts too.
    val measured = contentSize
    SideEffect {
        state.movesAnchor = movesAnchor
        if (measured != null) {
            state.onViewportSizeChanged(
                cols = measured.width / (cell.width * zoom),
                rows = measured.height / (cell.height * zoom),
            )
        }
        state.follow()
    }

    // The height adds the padding as the whole pixels the padding modifier
    // rounds it to, so a field sized to N rows measures as exactly N rows.
    val sized = if (rows != null) {
        modifier.height(with(density) { (cell.height * rows + TextFieldDisplayPadding.roundToPx() * 2).toDp() })
    } else {
        modifier.fillMaxSize()
    }
    val touched = if (touch) {
        sized.pointerInput(state, cell) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val dragDistance = TextFieldDisplayDragDistance.toPx()
                val padding = TextFieldDisplayPadding.roundToPx()

                // Where [position] is on screen relative to scroll, in cells.
                fun spotAt(position: Offset) = GridPointType(
                    row = (position.y - padding) / (cell.height * state.zoom),
                    col = (position.x - padding) / (cell.width * state.zoom),
                )

                var travel = Offset.Zero
                try {
                    do {
                        val event = awaitPointerEvent()
                        if (!state.dragging && !state.panning) {
                            if (event.changes.count { it.pressed } > 1) {
                                state.onPanStart()
                            } else {
                                travel += event.calculatePan()
                                if (travel.getDistance() > dragDistance) state.onDragStart()
                            }
                        }
                        if (state.panning) {
                            val centroid = event.calculateCentroid()
                            if (centroid.isSpecified) {
                                state.onZoom(event.calculateZoom(), spotAt(centroid))
                            }
                        }
                        val pan = event.calculatePan()
                        val cols = pan.x / (cell.width * state.zoom)
                        val rows = pan.y / (cell.height * state.zoom)
                        if (state.panning) state.onPanMove(cols, rows) else state.onDragMove(cols, rows)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    if (!state.dragging && !state.panning) state.onTap(spotAt(down.position))
                } finally {
                    state.onRelease()
                }
            }
        }
    } else {
        sized
    }
    Box(
        modifier = touched
            .background(colors.background)
            .clipToBounds(),
    ) {
        // Caps stick out past the caret bar, so the content sits in a padded
        // area and the clip stays on the outer box.
        TextGridUI(
            grid = state.grid,
            fixed = state.fixed,
            moving = state.moving,
            range = state.range,
            scroll = { state.scroll },
            colors = colors,
            fontSize = fontSize,
            zoom = zoom,
            blink = blink && !state.dragging,
            modifier = Modifier
                .fillMaxSize()
                .padding(TextFieldDisplayPadding)
                .onSizeChanged { contentSize = it },
        )
    }
}
