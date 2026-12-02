package io.scottmckenzie.brick.config

data class PartialLayoutVibrateType(
    val actionStart: VibrationSettingType? = null,
    val actionCancel: VibrationSettingType? = null,
    val actionChoose: VibrationSettingType? = null,
)
