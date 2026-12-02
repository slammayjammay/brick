package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.LayoutVibrateType
import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.VibrationSettingType

internal object VibrateSection {
    fun merge(base: PartialLayoutVibrateType?, top: PartialLayoutVibrateType?): PartialLayoutVibrateType? =
        Tables.merge(base, top) { b, t ->
            PartialLayoutVibrateType(
                actionStart = t.actionStart ?: b.actionStart,
                actionCancel = t.actionCancel ?: b.actionCancel,
                actionChoose = t.actionChoose ?: b.actionChoose,
            )
        }

    // A vibration no level sets is off.
    fun resolve(vibrate: PartialLayoutVibrateType?): LayoutVibrateType = LayoutVibrateType(
        actionStart = on(vibrate?.actionStart),
        actionCancel = on(vibrate?.actionCancel),
        actionChoose = on(vibrate?.actionChoose),
    )

    private fun on(setting: VibrationSettingType?) = (setting as? VibrationSettingType.On)?.vibration
}
