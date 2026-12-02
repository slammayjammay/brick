package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.gesture.RepeatType

data class LayoutConfigType(
    val displayMode: DisplayModeType,
    val gestureThreshold: Int,
    val holdDelayMs: Long,
    // What a binding's repeat falls back to, per field.
    val repeat: RepeatType,
    val notifier: LayoutNotifierType,
    val overlay: LayoutOverlayType,
    val theme: LayoutThemeType,
    val vibrate: LayoutVibrateType,
)
