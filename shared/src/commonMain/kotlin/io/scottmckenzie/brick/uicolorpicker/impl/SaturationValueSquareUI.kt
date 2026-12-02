package io.scottmckenzie.brick.uicolorpicker.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.ColorHsva
import io.scottmckenzie.brick.color.ColorHsvaType
import io.scottmckenzie.brick.color.toCompose

private val SQUARE_CORNER = RoundedCornerShape(8.dp)

// Saturation runs left to right and value runs bottom to top, at [hue].
//
// [fillHeight] makes it fill the height it is given; otherwise it is as tall
// as it is wide, which needs an unbounded height.
@Composable
internal fun SaturationValueSquareUI(
    hue: Float,
    saturation: Float,
    value: Float,
    onChange: (saturation: Float, value: Float, commit: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val hueColor = remember(hue) {
        ColorHsva.toColor(ColorHsvaType.of(hue, 1f, 1f, 1f)).toCompose()
    }
    val sized = if (fillHeight) {
        modifier.fillMaxSize()
    } else {
        modifier.fillMaxWidth().aspectRatio(1f)
    }
    ColorDragAreaUI(
        x = saturation,
        y = 1f - value,
        onChange = { x, y, commit -> onChange(x, 1f - y, commit) },
        modifier = sized
            .clip(SQUARE_CORNER)
            .background(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black))),
    )
}
