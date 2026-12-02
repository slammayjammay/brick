package io.scottmckenzie.brick.uicolorpicker.impl

import io.scottmckenzie.brick.color.ColorHsvaType

internal data class ColorPickerStateType(
    val hsva: ColorHsvaType,
    val hexText: String,
    val alphaText: String,
)
