package io.scottmckenzie.brick.uicolorpicker.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.ColorHsva
import io.scottmckenzie.brick.color.ColorHsvaType
import io.scottmckenzie.brick.color.toCompose

private val SLIDER_HEIGHT = 16.dp
private val CHECKER_CELL = 8.dp
private val CHECKER_LIGHT = Color(0xFFCCCCCC)
private val CHECKER_DARK = Color(0xFF999999)

// What a slider's track is painted with.
internal object ColorSliderTrack {
    // Every hue, from red back around to red.
    val hue: Brush = Brush.horizontalGradient(
        (0..6).map { ColorHsva.toColor(ColorHsvaType.of(it * 60f, 1f, 1f, 1f)).toCompose() },
    )

    // [color] from clear to opaque.
    fun alpha(color: Color): Brush = Brush.horizontalGradient(
        listOf(color.copy(alpha = 0f), color.copy(alpha = 1f)),
    )
}

// A horizontal slider with a pill-shaped track. [fraction] is the thumb's
// place along the track, 0 to 1. The caller gives the width through [modifier].
@Composable
internal fun ColorSliderUI(
    fraction: Float,
    onChange: (fraction: Float, commit: Boolean) -> Unit,
    track: Brush,
    modifier: Modifier = Modifier,
    checkerboard: Boolean = false,
) {
    val checkerCellPx = with(LocalDensity.current) { CHECKER_CELL.toPx() }
    ColorDragAreaUI(
        x = fraction,
        y = 0.5f,
        onChange = { x, _, commit -> onChange(x, commit) },
        modifier = modifier
            .height(SLIDER_HEIGHT)
            .clip(RoundedCornerShape(SLIDER_HEIGHT / 2))
            .then(if (checkerboard) Modifier.drawBehind { drawCheckerboard(checkerCellPx) } else Modifier)
            .background(track),
    )
}

private fun DrawScope.drawCheckerboard(cell: Float) {
    if (cell <= 0f) return
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val light = (row + col) % 2 == 0
            drawRect(
                color = if (light) CHECKER_LIGHT else CHECKER_DARK,
                topLeft = Offset(col * cell, row * cell),
                size = Size(cell, cell),
            )
        }
    }
}
