package io.scottmckenzie.brick.brickui.impl

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.scottmckenzie.brick.config.VibrationType

internal object VibrationHaptics {
    fun of(vibration: VibrationType): HapticFeedbackType = when (vibration) {
        VibrationType.Confirm -> HapticFeedbackType.Confirm
        VibrationType.ContextClick -> HapticFeedbackType.ContextClick
        VibrationType.GestureEnd -> HapticFeedbackType.GestureEnd
        VibrationType.GestureThresholdActivate -> HapticFeedbackType.GestureThresholdActivate
        VibrationType.KeyboardTap -> HapticFeedbackType.KeyboardTap
        VibrationType.LongPress -> HapticFeedbackType.LongPress
        VibrationType.Reject -> HapticFeedbackType.Reject
        VibrationType.SegmentFrequentTick -> HapticFeedbackType.SegmentFrequentTick
        VibrationType.SegmentTick -> HapticFeedbackType.SegmentTick
        VibrationType.TextHandleMove -> HapticFeedbackType.TextHandleMove
        VibrationType.ToggleOff -> HapticFeedbackType.ToggleOff
        VibrationType.ToggleOn -> HapticFeedbackType.ToggleOn
        VibrationType.VirtualKey -> HapticFeedbackType.VirtualKey
    }
}
