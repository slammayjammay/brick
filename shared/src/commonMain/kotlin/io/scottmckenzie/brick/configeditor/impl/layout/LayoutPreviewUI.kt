package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.brickcore.BrickCore
import io.scottmckenzie.brick.brickcore.NotifierType
import io.scottmckenzie.brick.brickui.BrickGridUI
import io.scottmckenzie.brick.brickui.KeyboardThemeColors
import io.scottmckenzie.brick.buffer.Buffer
import io.scottmckenzie.brick.buffer.BufferViewUI
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.placement.KeyboardPlacement

// A config editor preview you can touch: draws [layout] through a core kept for
// as long as the preview is on screen, so a held key keeps its press while
// [layout] changes. Presses reach the core; a tap with no movement also
// reaches [onCellTap]. Only the grid is drawn, since the full keyboard sizes
// itself to the whole screen. The grid keeps the shape it has on this device's
// screen in [orientation], or in the screen's current orientation when null.
// With [showBuffer] the layout's buffer box holds a stand-in buffer whose caret
// moves by touch; without it the cells under the box show.
@Composable
internal fun LayoutPreviewUI(
    layout: LayoutType,
    orientation: OrientationType?,
    modifier: Modifier = Modifier,
    notification: NotifierType? = null,
    onCellTap: (CellPositionType) -> Unit = {},
    showBuffer: Boolean = true,
) {
    val core = remember {
        BrickCore(configOf(layout)).apply {
            switchLayout(layout.name)
            setNotification(notification)
        }
    }
    // The core has no buffer, so the preview holds its own, with the whole word
    // selected.
    val demoBuffer = remember { Buffer().apply { replaceContent("Brick", 0, 5); focus(true) } }
    val aspectRatio = bodyAspectRatio(layout.geometry, orientation) ?: return
    SideEffect {
        core.show(layout)
        core.setNotification(notification)
    }
    BrickGridUI(
        holder = core.state,
        onInput = { row, col, input ->
            core.onInput(row, col, input)
            if (input is GestureEventType.Released && input.path.isEmpty()) onCellTap(CellPositionType(row, col))
        },
        bufferContent = if (showBuffer) {
            { fontSize ->
                BufferViewUI(
                    demoBuffer,
                    KeyboardThemeColors.buffer(layout.config.theme),
                    fontSize,
                    onSelect = demoBuffer::moveSelection,
                    touch = true,
                )
            }
        } else {
            null
        },
        modifier = modifier.aspectRatio(aspectRatio),
    )
}

// Width over height of a keyboard body with [geometry] on this device's screen,
// turned to [orientation]. Null while the window has no size yet.
@Composable
private fun bodyAspectRatio(geometry: GeometryType, orientation: OrientationType?): Float? {
    val window = LocalWindowInfo.current.containerSize
    if (window.width == 0 || window.height == 0) return null
    val (widthDp, heightDp) = with(LocalDensity.current) { window.width.toDp().value to window.height.toDp().value }
    val (screenWidthDp, screenHeightDp) = when (orientation) {
        OrientationType.PORTRAIT -> minOf(widthDp, heightDp) to maxOf(widthDp, heightDp)
        OrientationType.LANDSCAPE -> maxOf(widthDp, heightDp) to minOf(widthDp, heightDp)
        null -> widthDp to heightDp
    }
    val placement = KeyboardPlacement(
        left = geometry.left,
        width = geometry.width,
        height = geometry.height,
        lift = geometry.lift,
        boxWidthDp = screenWidthDp,
        boxHeightDp = screenHeightDp,
    )
    return placement.bodyWidthDp / placement.bodyHeightDp
}

private fun configOf(layout: LayoutType) = ConfigType(layouts = listOf(layout), hostFieldRules = emptyList())

// Loads a config holding only [layout] and switches to it.
private fun BrickCore.show(layout: LayoutType) {
    load(configOf(layout))
    switchLayout(layout.name)
}
