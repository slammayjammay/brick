package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType

// A finger performing [gesture]: down at the cell center at time 0, up at the
// last keyframe's time. A Hold rests for [holdDelayMs] plus the margin, so the
// hold is detected while the finger rests.
internal class FingerPath(
    gesture: GestureType,
    holdDelayMs: Long,
    motion: FingerMotionType = FingerMotionType(),
) {
    val keyframes: List<FingerKeyframeType> = keyframesOf(gesture, holdDelayMs, motion)

    // The finger is down from time 0 until this time.
    val durationMs: Long = keyframes.last().timeMs

    // Where the finger is when it lifts.
    val liftOffset: FingerOffsetType get() = keyframes.last().offset

    // Where the finger is at [timeMs], or null when it is up: before the first
    // keyframe, and from the last keyframe on.
    fun fingerAt(timeMs: Long): FingerOffsetType? {
        if (timeMs < keyframes.first().timeMs || timeMs >= durationMs) return null
        val end = keyframes.indexOfFirst { it.timeMs > timeMs }
        val from = keyframes[end - 1]
        val to = keyframes[end]
        val fraction = (timeMs - from.timeMs).toFloat() / (to.timeMs - from.timeMs)
        return FingerOffsetType(
            xDp = from.offset.xDp + (to.offset.xDp - from.offset.xDp) * fraction,
            yDp = from.offset.yDp + (to.offset.yDp - from.offset.yDp) * fraction,
        )
    }
}

private fun keyframesOf(
    gesture: GestureType,
    holdDelayMs: Long,
    motion: FingerMotionType,
): List<FingerKeyframeType> {
    var timeMs = 0L
    var offset = FingerOffsetType(0f, 0f)
    val keyframes = mutableListOf(FingerKeyframeType(timeMs, offset))

    fun rest(durationMs: Long) {
        timeMs += durationMs
        keyframes += FingerKeyframeType(timeMs, offset)
    }

    fun move(direction: DirectionType) {
        val distance = motion.swipeDistanceDp
        offset = when (direction) {
            DirectionType.Up -> offset.copy(yDp = offset.yDp - distance)
            DirectionType.Down -> offset.copy(yDp = offset.yDp + distance)
            DirectionType.Left -> offset.copy(xDp = offset.xDp - distance)
            DirectionType.Right -> offset.copy(xDp = offset.xDp + distance)
            DirectionType.Hold -> offset
        }
        timeMs += motion.moveMs
        keyframes += FingerKeyframeType(timeMs, offset)
    }

    rest(motion.pressLingerMs)
    gesture.forEachIndexed { i, direction ->
        if (direction == DirectionType.Hold) {
            rest(holdDelayMs + motion.holdMarginMs)
            return@forEachIndexed
        }
        move(direction)
        when (gesture.getOrNull(i + 1)) {
            null -> rest(motion.releaseLingerMs)
            DirectionType.Hold -> {}
            else -> rest(motion.turnLingerMs)
        }
    }
    return keyframes
}
