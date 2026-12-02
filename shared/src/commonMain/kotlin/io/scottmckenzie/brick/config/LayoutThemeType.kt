package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.color.ColorType

data class LayoutThemeType(
    val containerBg: ColorType,
    val keyboardBorder: ColorType,
    val keyBg: ColorType,
    val keyFg: ColorType,
    val keyPressedBg: ColorType,
    val keyPressedFg: ColorType,
    val overlayBg: ColorType,
    val overlayFg: ColorType,
    val notifierBg: ColorType,
    val notifierFg: ColorType,
    val bufferCursor: ColorType,
    val bufferGoalpost: ColorType,
    val bufferGoalpostEnds: ColorType,
    val bufferHighlight: ColorType,
    val bufferUnfocusedScrim: ColorType,
)
