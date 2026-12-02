package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.color.ColorType

data class PartialLayoutThemeType(
    val containerBg: ColorType? = null,
    val keyboardBorder: ColorType? = null,
    val keyBg: ColorType? = null,
    val keyFg: ColorType? = null,
    val keyPressedBg: ColorType? = null,
    val keyPressedFg: ColorType? = null,
    val overlayBg: ColorType? = null,
    val overlayFg: ColorType? = null,
    val notifierBg: ColorType? = null,
    val notifierFg: ColorType? = null,
    val bufferCursor: ColorType? = null,
    val bufferGoalpost: ColorType? = null,
    val bufferGoalpostEnds: ColorType? = null,
    val bufferHighlight: ColorType? = null,
    val bufferUnfocusedScrim: ColorType? = null,
)
