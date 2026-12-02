package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.PartialHoldType
import io.scottmckenzie.brick.config.PartialRepeatType
import io.scottmckenzie.brick.gesture.RepeatType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The values that decide how a press on a key plays out: the gesture
// threshold, the hold delay and the repeat.
internal object KeyPressSection {
    fun mergeHold(base: PartialHoldType?, top: PartialHoldType?): PartialHoldType? =
        Tables.merge(base, top) { b, t -> PartialHoldType(delay = t.delay ?: b.delay) }

    fun mergeRepeat(base: PartialRepeatType?, top: PartialRepeatType?): PartialRepeatType? =
        Tables.merge(base, top) { b, t ->
            PartialRepeatType(delayMs = t.delayMs ?: b.delayMs, rateMs = t.rateMs ?: b.rateMs)
        }

    fun gestureThresholdProblem(threshold: Int?): DisplayText? =
        if (threshold != null && threshold <= 0) DisplayText.Resource(Strings.config_gesture_threshold) else null

    fun holdProblem(hold: PartialHoldType?): DisplayText? {
        val delay = hold?.delay
        return if (delay != null && delay < 0) DisplayText.Resource(Strings.config_hold_delay_negative) else null
    }

    fun repeatProblem(repeat: PartialRepeatType?): DisplayText? {
        val delay = repeat?.delayMs
        val rate = repeat?.rateMs
        return when {
            delay != null && delay < 0 -> DisplayText.Resource(Strings.config_repeat_delay_negative)
            rate != null && rate <= 0 -> DisplayText.Resource(Strings.config_repeat_rate)
            else -> null
        }
    }

    fun resolveGestureThreshold(threshold: Int?): Int = threshold ?: ConfigDefaults.GESTURE_THRESHOLD_DP

    fun resolveHoldDelay(hold: PartialHoldType?): Long = hold?.delay ?: ConfigDefaults.HOLD_DELAY_MS

    // [repeat] with what it leaves out taken from [fallback].
    fun resolveRepeat(repeat: PartialRepeatType?, fallback: RepeatType): RepeatType = RepeatType(
        delayMs = repeat?.delayMs ?: fallback.delayMs,
        rateMs = repeat?.rateMs ?: fallback.rateMs,
    )
}
