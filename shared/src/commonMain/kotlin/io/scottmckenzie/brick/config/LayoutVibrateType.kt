package io.scottmckenzie.brick.config

// A null vibration is off.
data class LayoutVibrateType(
    val actionStart: VibrationType?,
    val actionCancel: VibrationType?,
    val actionChoose: VibrationType?,
)
