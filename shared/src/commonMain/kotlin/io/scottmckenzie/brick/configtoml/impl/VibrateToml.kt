package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.localization.Strings

internal object VibrateToml {
    val FIELDS = TomlFields(PartialLayoutVibrateType(), listOf(
        vibration("action_start", { it.actionStart }) { v, s -> v.copy(actionStart = s) },
        vibration("action_cancel", { it.actionCancel }) { v, s -> v.copy(actionCancel = s) },
        vibration("action_choose", { it.actionChoose }) { v, s -> v.copy(actionChoose = s) },
    ))

    // An empty name turns the vibration off.
    private fun vibration(
        key: String,
        get: (PartialLayoutVibrateType) -> VibrationSettingType?,
        set: (PartialLayoutVibrateType, VibrationSettingType) -> PartialLayoutVibrateType,
    ) = TomlField(
        key, get, set,
        { value ->
            val name = value.asText()
            if (name.isEmpty()) {
                VibrationSettingType.Off
            } else {
                VibrationType.entries.find { it.name == name }?.let { VibrationSettingType.On(it) }
                    ?: value.fail(Strings.toml_unknown_vibration, name)
            }
        },
        { setting ->
            TomlWriter.string(
                when (setting) {
                    VibrationSettingType.Off -> ""
                    is VibrationSettingType.On -> setting.vibration.name
                },
            )
        },
    )
}
