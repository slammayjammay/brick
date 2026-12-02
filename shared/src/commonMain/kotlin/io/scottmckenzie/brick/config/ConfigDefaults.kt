package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.gesture.RepeatType


// What a config value resolves to when no level of the config sets it.
object ConfigDefaults {
    val DISPLAY_MODE = DisplayModeType.Docked
    const val GESTURE_THRESHOLD_DP = 25
    const val HOLD_DELAY_MS = 400L
    val REPEAT = RepeatType(delayMs = 400L, rateMs = 40L)
    val GEOMETRY = GeometryType(left = 0f, width = 1f, height = 0.5f, lift = 0f)
    val NOTIFIER = LayoutNotifierType(
        position = PositionType(left = 0.0f, top = 0.75f, right = 1.0f, bottom = 1.0f),
        timeout = 2000L,
    )
    val OVERLAY = LayoutOverlayType(
        position = PositionType(left = 0.6f, top = 0.6f, right = 0.95f, bottom = 0.95f),
    )
    val THEME = LayoutThemeType(
        containerBg = ColorType(0x000000ffu),
        keyboardBorder = ColorType(0x9d462fffu),
        keyBg = ColorType(0x5b291cffu),
        keyFg = ColorType(0xffffffd9u),
        keyPressedBg = ColorType(0x732d1affu),
        keyPressedFg = ColorType(0xffffffffu),
        overlayBg = ColorType(0xa25740ffu),
        overlayFg = ColorType(0xffffffffu),
        notifierBg = ColorType(0xd07245ffu),
        notifierFg = ColorType(0xffffffffu),
        bufferCursor = ColorType(0xffcbadffu),
        bufferGoalpost = ColorType(0xffcbadffu),
        bufferGoalpostEnds = ColorType(0xff722fffu),
        bufferHighlight = ColorType(0xf88359b2u),
        bufferUnfocusedScrim = ColorType(0x5b291c66u),
    )

    // Every row and every column the same size.
    fun gridWeights(rowCount: Int, colCount: Int) = GridWeightsType(
        rowWeights = List(rowCount) { 1f / rowCount },
        colWeights = List(colCount) { 1f / colCount },
    )
}
