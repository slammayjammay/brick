package io.scottmckenzie.brick.gesture

class GesturePress(
    private val threshold: Float,
    private val holdDelayMs: Long,
    private val gestures: GestureSetType,
) {

    private enum class Phase { Idle, Tracking, Ended }
    private var phase = Phase.Idle

    private val segments = mutableListOf<DirectionType>()
    private var pivotX = 0f
    private var pivotY = 0f

    private var restStartMs: Long? = null

    private var repeat: RepeatType? = null
    private var repeatDueMs: Long? = null

    val holdDueAt: Long?
        get() {
            if (phase != Phase.Tracking) return null
            val start = restStartMs ?: return null
            return if (gestures.continuesIntoHold(segments)) start + holdDelayMs else null
        }

    val repeatDueAt: Long?
        get() = if (phase == Phase.Tracking) repeatDueMs else null

    val nextDueAt: Long?
        get() = listOfNotNull(holdDueAt, repeatDueAt).minOrNull()

    fun onDown(x: Float, y: Float, timeMs: Long): GestureEventType? {
        if (phase != Phase.Idle) return null
        phase = Phase.Tracking
        pivotX = x
        pivotY = y
        restStartMs = timeMs
        startRepeat(timeMs)
        return GestureEventType.Started
    }

    fun onMove(x: Float, y: Float, timeMs: Long): GestureEventType? {
        if (phase != Phase.Tracking) return null
        val held = holdIfDue(timeMs)
        val extended = extend(x, y, timeMs)
        return if (held || extended) GestureEventType.PathChanged(segments.toList()) else null
    }

    fun onUp(x: Float, y: Float, timeMs: Long): GestureEventType? {
        if (phase != Phase.Tracking) return null
        holdIfDue(timeMs)
        extend(x, y, timeMs)
        phase = Phase.Ended
        return GestureEventType.Released(segments.toList())
    }

    fun onTick(timeMs: Long): GestureEventType? {
        if (phase != Phase.Tracking) return null
        if (holdIfDue(timeMs)) return GestureEventType.PathChanged(segments.toList())
        val due = repeatDueMs ?: return null
        if (timeMs < due) return null
        repeatDueMs = due + checkNotNull(repeat).rateMs
        return GestureEventType.RepeatTick(segments.toList())
    }

    fun tickUntil(timeMs: Long): List<GestureEventType> = buildList {
        while (true) {
            val due = nextDueAt ?: break
            if (due > timeMs) break
            onTick(due)?.let(::add)
        }
    }

    fun onCancel(): GestureEventType? {
        if (phase != Phase.Tracking) return null
        phase = Phase.Ended
        return GestureEventType.Cancelled
    }

    private fun holdIfDue(timeMs: Long): Boolean {
        val due = holdDueAt ?: return false
        if (timeMs < due) return false
        segments.add(DirectionType.Hold)
        restStartMs = null
        startRepeat(due)
        return true
    }

    private fun extend(x: Float, y: Float, timeMs: Long): Boolean {
        val dir = classifyDirection(x - pivotX, y - pivotY) ?: return false
        pivotX = x
        pivotY = y
        if (dir == segments.lastOrNull()) return false
        segments.add(dir)
        restStartMs = timeMs
        startRepeat(timeMs)
        return true
    }

    private fun startRepeat(timeMs: Long) {
        repeat = gestures.repeatFor(segments)
        repeatDueMs = repeat?.let { timeMs + it.delayMs }
    }

    private fun classifyDirection(dx: Float, dy: Float): DirectionType? {
        val min = threshold.coerceAtLeast(MIN_THRESHOLD)
        if (dx * dx + dy * dy < min * min) return null
        val adx = if (dx < 0) -dx else dx
        val ady = if (dy < 0) -dy else dy
        return when {
            ady > adx && dy < 0 -> DirectionType.Up
            ady > adx           -> DirectionType.Down
            dx < 0              -> DirectionType.Left
            else                -> DirectionType.Right
        }
    }

    private companion object {
        const val MIN_THRESHOLD = 1f
    }
}
