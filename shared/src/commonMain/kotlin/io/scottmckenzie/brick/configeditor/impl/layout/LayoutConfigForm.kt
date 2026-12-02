package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.PartialHoldType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutNotifierType
import io.scottmckenzie.brick.config.PartialLayoutOverlayType
import io.scottmckenzie.brick.config.PartialLayoutVibrateType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.configeditor.impl.FormNumbers
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings

// What the layout config screen holds: the text of every box exactly as typed,
// and the display mode and vibration choices. Overlay and notifier hold their four edges in
// left/top/right/bottom order.
internal data class LayoutConfigForm(
    // Null when not set.
    val displayMode: DisplayModeType? = null,
    val gestureThreshold: String = "",
    val holdDelay: String = "",
    val repeatDelay: String = "",
    val repeatRate: String = "",
    // Null when not set.
    val vibrateStart: VibrationSettingType? = null,
    val vibrateCancel: VibrationSettingType? = null,
    val vibrateChoose: VibrationSettingType? = null,
    val overlay: List<String> = List(4) { "" },
    val notifier: List<String> = List(4) { "" },
    val notifierTimeout: String = "",
) {
    // The form folded back into [base]. Throws when a box does not parse, or
    // when only some of a position's four boxes are filled. Clearing every box
    // of the overlay removes it.
    fun applyTo(base: PartialLayoutConfigType): PartialLayoutConfigType {
        val repeatDelayVal = FormNumbers.optionalWholeNumber(repeatDelay, Strings.editor_field_repeat_delay)
        val repeatRateVal = FormNumbers.optionalWholeNumber(repeatRate, Strings.editor_field_repeat_rate)
        val overlayPosition = positionOrNull(overlay, OVERLAY_FIELD_NAMES, Strings.editor_overlay_incomplete)
        val notifierPosition = positionOrNull(notifier, NOTIFIER_FIELD_NAMES, Strings.editor_notifier_incomplete)
        val notifierTimeoutVal = FormNumbers.optionalWholeNumber(notifierTimeout, Strings.editor_field_notifier_timeout)
            ?: base.notifier?.timeout

        return base.copy(
            displayMode = displayMode,
            gestureThreshold = FormNumbers.optionalWholeNumber(gestureThreshold, Strings.editor_field_gesture_threshold)?.toInt(),
            hold = FormNumbers.optionalWholeNumber(holdDelay, Strings.editor_field_hold_delay)?.let { PartialHoldType(it) },
            repeat = if (repeatDelayVal == null && repeatRateVal == null) {
                null
            } else {
                PartialRepeatType(repeatDelayVal, repeatRateVal)
            },
            vibrate = PartialLayoutVibrateType(vibrateStart, vibrateCancel, vibrateChoose)
                .takeIf { it != PartialLayoutVibrateType() },
            overlay = overlayPosition?.let { PartialLayoutOverlayType(position = it) },
            notifier = if (notifierPosition == null && notifierTimeout.isBlank()) {
                null
            } else {
                PartialLayoutNotifierType(position = notifierPosition, timeout = notifierTimeoutVal)
            },
        )
    }

    companion object {
        fun of(config: PartialLayoutConfigType): LayoutConfigForm = LayoutConfigForm(
            displayMode = config.displayMode,
            gestureThreshold = config.gestureThreshold?.toString() ?: "",
            holdDelay = config.hold?.delay?.toString() ?: "",
            repeatDelay = config.repeat?.delayMs?.toString() ?: "",
            repeatRate = config.repeat?.rateMs?.toString() ?: "",
            vibrateStart = config.vibrate?.actionStart,
            vibrateCancel = config.vibrate?.actionCancel,
            vibrateChoose = config.vibrate?.actionChoose,
            overlay = config.overlay?.position?.edges()?.map { it.toString() } ?: List(4) { "" },
            notifier = config.notifier?.position?.edges()?.map { it.toString() } ?: List(4) { "" },
            notifierTimeout = config.notifier?.timeout?.toString() ?: "",
        )
    }
}

// The edges in the order the boxes show them.
private fun PositionType.edges(): List<Float> = listOf(left, top, right, bottom)

// [boxes] as a position, or null when all four are blank. [incomplete] is the
// failure when only some are filled.
private fun positionOrNull(
    boxes: List<String>,
    fieldNames: List<String>,
    incomplete: String,
): PositionType? {
    if (boxes.all { it.isBlank() }) return null
    if (boxes.any { it.isBlank() }) throw DisplayTextException(DisplayText.Resource(incomplete))
    val edges = boxes.mapIndexed { i, s -> FormNumbers.number(s, fieldNames[i]) }
    return PositionType(edges[0], edges[1], edges[2], edges[3])
}

private val OVERLAY_FIELD_NAMES = listOf(
    Strings.editor_field_overlay_left,
    Strings.editor_field_overlay_top,
    Strings.editor_field_overlay_right,
    Strings.editor_field_overlay_bottom,
)
private val NOTIFIER_FIELD_NAMES = listOf(
    Strings.editor_field_notifier_left,
    Strings.editor_field_notifier_top,
    Strings.editor_field_notifier_right,
    Strings.editor_field_notifier_bottom,
)
