package io.scottmckenzie.brick.color

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

fun ColorType.toCompose(): Color = Color(red = red, green = green, blue = blue, alpha = alpha)

fun Color.toColorType(): ColorType {
    val argb = toArgb().toUInt()
    return ColorType((argb shl 8) or (argb shr 24))
}
