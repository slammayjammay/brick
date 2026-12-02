package io.scottmckenzie.brick.config

sealed interface VibrationSettingType {
    data object Off : VibrationSettingType
    data class On(val vibration: VibrationType) : VibrationSettingType
}
