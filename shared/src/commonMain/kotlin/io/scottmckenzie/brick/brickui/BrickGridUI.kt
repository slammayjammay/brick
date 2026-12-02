package io.scottmckenzie.brick.brickui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toRect
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.KeyCellType
import io.scottmckenzie.brick.config.LayoutNotifierType
import io.scottmckenzie.brick.config.LayoutOverlayType
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickui.impl.BrickKeyUI
import io.scottmckenzie.brick.brickui.impl.BrickNotifierUI
import io.scottmckenzie.brick.brickui.impl.BrickOverlayUI
import io.scottmckenzie.brick.brickui.impl.KeyLabels
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.placement.GridPlacement
import io.scottmckenzie.brick.placement.GridRectType
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow

private const val KEY_FONT_PER_KEYBOARD_HEIGHT = 0.085f
private const val KEY_FONT_PER_KEYBOARD_WIDTH = 0.05f
private const val KEY_MIN_FONT_DP = 12f

// TODO: armedModifiers is read for the whole keyboard, so arming a modifier
// re-runs every cell. Only the cells and popup whose labels use a $ token
// need it.

// Draws the keyboard's active layout from [holder]: the keys, the buffer view,
// the swipe popup and the notification. Key presses go out through [onInput]
// as (row, col, message). With [onInput] null the keys take no touch. The
// buffer view's box holds [bufferContent], given the keys' font size; with it
// null nothing draws there. A tap on the notification goes out through
// [onNotificationTap] with its id; with it null the notification takes no
// touch. With no active layout it draws an empty box.
//
// The pressed keys are part of the state, so during real touches the press
// look and the swipe popup only update when the caller forwards [onInput] to
// its core's onInput.
@Composable
fun BrickGridUI(
    holder: StateFlow<BrickStateType>,
    onInput: ((row: Int, col: Int, input: GestureEventType) -> Unit)?,
    onNotificationTap: ((id: Long) -> Unit)? = null,
    bufferContent: (@Composable (fontSize: TextUnit) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val layout by holder.collectSliceAsState { it.activeLayout }
    val armedModifiers by holder.collectSliceAsState { it.armedModifiers }
    val theme = layout.config.theme
    val gridWeights = layout.gridWeights

    // The armed modifiers are replaced wholesale on every change, so they
    // are a sound remember key.
    val labels = remember(armedModifiers) { KeyLabels(armedModifiers) }

    BoxWithConstraints(modifier = modifier) {
        val keyboardWidthDp = maxWidth
        val keyboardHeightDp = maxHeight
        val keyFont = keyFontSize(keyboardWidthDp, keyboardHeightDp)
        // In px, so each key's edges land on whole px.
        val grid = GridPlacement(
            bodyWidth = constraints.maxWidth.toFloat(),
            bodyHeight = constraints.maxHeight.toFloat(),
            rowCount = layout.cells.size,
            colCount = layout.cells.firstOrNull()?.size ?: 0,
            rowWeights = gridWeights.rowWeights,
            colWeights = gridWeights.colWeights,
            density = LocalDensity.current.density,
        )
        val cellRects = layout.cells.mapIndexed { i, rowSlots ->
            List(rowSlots.size) { j -> grid.cell(i, j).toPx() }
        }
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .gridBorders(cellRects.flatten(), theme.keyboardBorder.toCompose()),
        )
        layout.cells.forEachIndexed { i, rowSlots ->
            rowSlots.forEachIndexed { j, slot ->
                BrickGridUICell(
                    slot, i, j,
                    holder,
                    keyFont,
                    theme, labels,
                    onInput?.let { send -> { input -> send(i, j, input) } },
                    Modifier.placeAt(cellRects[i][j]),
                )
            }
        }



        val buffer = layout.buffer
        if (buffer != null && bufferContent != null) {
            val rect = grid.box(
                startRow = buffer.start.row,
                startCol = buffer.start.col,
                endRow = buffer.end.row,
                endCol = buffer.end.col,
            )
            Box(modifier = Modifier.placeAt(rect.toPx())) {
                bufferContent(keyFont)
            }
        }
        BrickGridUIPopup(
            holder = holder,
            overlay = layout.config.overlay,
            theme = theme,
            labels = labels,
            keyboardWidthDp = keyboardWidthDp,
            keyboardHeightDp = keyboardHeightDp,
        )
        BrickGridUINotifier(
            holder = holder,
            notifier = layout.config.notifier,
            theme = theme,
            keyboardWidthDp = keyboardWidthDp,
            keyboardHeightDp = keyboardHeightDp,
            onTap = onNotificationTap,
        )
    }
}

// [this] in px, each edge rounded on its own so that neighboring cells keep
// the border between them the same width.
private fun GridRectType.toPx(): IntRect =
    IntRect(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())

// Sizes this to [rect] and moves it there, from the parent's top-left corner.
private fun Modifier.placeAt(rect: IntRect): Modifier = layout { measurable, _ ->
    val width = rect.width.coerceAtLeast(0)
    val height = rect.height.coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(rect.left, rect.top) }
}

// Paints [color] over the parts of this box no cell covers: the border
// around the cells and between them. Cells are left unpainted, so a
// see-through key color shows the container behind it.
private fun Modifier.gridBorders(cells: List<IntRect>, color: Color): Modifier = drawWithCache {
    val covered = Path().apply { cells.forEach { addRect(it.toRect()) } }
    val whole = Path().apply { addRect(size.toRect()) }
    val borders = Path.combine(PathOperation.Difference, whole, covered)
    onDrawBehind { drawPath(borders, color) }
}

// One font size for every key in every layout, from the keyboard's size alone.
// Limited by its height and by its width. Never below KEY_MIN_FONT_DP.
@Composable
private fun keyFontSize(keyboardWidthDp: Dp, keyboardHeightDp: Dp): TextUnit {
    val fontDp = minOf(
        keyboardHeightDp.value * KEY_FONT_PER_KEYBOARD_HEIGHT,
        keyboardWidthDp.value * KEY_FONT_PER_KEYBOARD_WIDTH,
    ).coerceAtLeast(KEY_MIN_FONT_DP)
    // Dp to sp cancels the system font scale, so text doesn't outgrow its cell.
    return with(LocalDensity.current) { fontDp.dp.toSp() }
}

// The notification. Its own composable so that a notice redraws only this
// box, not the keys.
@Composable
private fun BrickGridUINotifier(
    holder: StateFlow<BrickStateType>,
    notifier: LayoutNotifierType,
    theme: LayoutThemeType,
    keyboardWidthDp: Dp,
    keyboardHeightDp: Dp,
    onTap: ((id: Long) -> Unit)?,
) {
    val notification by holder.collectSliceAsState { it.notification }
    val active = notification ?: return
    Box(
        modifier = Modifier
            .keyboardFraction(notifier.position, keyboardWidthDp, keyboardHeightDp)
            .testTag("notifier"),
    ) {
        val notifierBgColor = theme.notifierBg.toCompose()
        val notifierFgColor = theme.notifierFg.toCompose()
        BrickNotifierUI(
            message = active.message,
            modifier = Modifier
                .fillMaxSize()
                .background(notifierBgColor)
                .then(
                    if (onTap == null) {
                        Modifier
                    } else {
                        Modifier.clickable(interactionSource = null, indication = null) { onTap(active.id) }
                    },
                ),
            color = notifierFgColor,
        )
    }
}

// The swipe popup for the last key pressed. Its own composable so that a
// swipe redraws only the popup, not the keys.
@Composable
private fun BrickGridUIPopup(
    holder: StateFlow<BrickStateType>,
    overlay: LayoutOverlayType,
    theme: LayoutThemeType,
    labels: KeyLabels,
    keyboardWidthDp: Dp,
    keyboardHeightDp: Dp,
) {
    val pressed by holder.collectSliceAsState { it.tracker.overlay }
    val brick = pressed ?: return
    Box(
        modifier = Modifier.keyboardFraction(overlay.position, keyboardWidthDp, keyboardHeightDp),
    ) {
        val overlayBgColor = theme.overlayBg.toCompose()
        val overlayFgColor = theme.overlayFg.toCompose()
        BrickOverlayUI(
            state = labels.brickOptions(brick.path, brick.gestures),
            modifier = Modifier.fillMaxSize().background(overlayBgColor),
            color = overlayFgColor,
        )
    }
}

private fun Modifier.keyboardFraction(
    position: PositionType,
    keyboardWidthDp: Dp,
    keyboardHeightDp: Dp,
): Modifier = this
    .offset(
        x = keyboardWidthDp * position.left,
        y = keyboardHeightDp * position.top,
    )
    .size(
        width = keyboardWidthDp * (position.right - position.left),
        height = keyboardHeightDp * (position.bottom - position.top),
    )

@Composable
private fun BrickGridUICell(
    slot: KeyCellType,
    row: Int,
    col: Int,
    holder: StateFlow<BrickStateType>,
    fontSize: TextUnit,
    theme: LayoutThemeType,
    labels: KeyLabels,
    onInput: ((GestureEventType) -> Unit)?,
    modifier: Modifier,
) {
    BrickKeyUI(
        holder = holder,
        row = row,
        col = col,
        onInput = onInput,
        fontSize = fontSize,
        label = slot.label?.let(labels::fill),
        modifier = modifier.testTag("brick-key-$row-$col"),
        theme = theme,
    )
}
