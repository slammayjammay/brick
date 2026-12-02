package io.scottmckenzie.brick.tutorial.impl.interactiondemo

// The finger is at [offset] at [timeMs]. Between two keyframes it moves in a
// straight line at a steady speed.
internal data class FingerKeyframeType(val timeMs: Long, val offset: FingerOffsetType)
