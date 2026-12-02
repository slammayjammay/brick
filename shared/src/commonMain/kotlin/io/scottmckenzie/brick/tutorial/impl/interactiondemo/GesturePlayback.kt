package io.scottmckenzie.brick.tutorial.impl.interactiondemo

import io.scottmckenzie.brick.brickcore.BrickStateType
import io.scottmckenzie.brick.brickui.BrickKeyPress
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.gesture.GestureType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// The finger's motion is fed to the gesture detection in steps of this much
// motion time, however far each seek jumps.
private const val SAMPLE_MS = 5L

// Plays [gesture] on the key at ([row], [col]) of the keyboard drawn from
// [holder]. The finger's motion goes through the same gesture detection a
// real key uses, and each message it produces goes to [onInput], as a real
// key's would. The caller moves the motion's time forward with [seek].
// When the active layout has no cell at ([row], [col]), nothing is played.
internal class GesturePlayback(
    private val holder: StateFlow<BrickStateType>,
    private val onInput: (row: Int, col: Int, input: GestureEventType) -> Unit,
    val row: Int,
    val col: Int,
    gesture: GestureType,
    motion: FingerMotionType = FingerMotionType(),
) {
    private val _finger = MutableStateFlow<FingerOffsetType?>(null)
    // Null while the finger is up.
    val finger: StateFlow<FingerOffsetType?> = _finger.asStateFlow()

    private val layoutConfig = holder.value.activeLayout
        .takeIf { it.cells.getOrNull(row)?.getOrNull(col) != null }
        ?.config

    // Null when nothing is played.
    private val path = layoutConfig?.let { FingerPath(gesture, it.holdDelayMs, motion) }

    // The finger is down from time 0 until this time.
    val durationMs: Long = path?.durationMs ?: 0L

    private val press = layoutConfig?.let { BrickKeyPress.of(it, holder.value.gesturesAt(row, col)) }
    private var nextSampleMs = 0L
    private var lifted = false
    private var seekedMs = Long.MIN_VALUE

    // Moves the motion to [timeMs], which never goes back.
    fun seek(timeMs: Long) {
        require(timeMs >= seekedMs) { "seek went back from $seekedMs to $timeMs" }
        seekedMs = timeMs
        val path = path ?: return
        val press = press ?: return
        while (!lifted && nextSampleMs <= timeMs && nextSampleMs < durationMs) {
            press.tickUntil(nextSampleMs).forEach(::send)
            val finger = checkNotNull(path.fingerAt(nextSampleMs))
            send(
                if (nextSampleMs == 0L) {
                    press.onDown(finger.xDp, finger.yDp, nextSampleMs)
                } else {
                    press.onMove(finger.xDp, finger.yDp, nextSampleMs)
                },
            )
            nextSampleMs += SAMPLE_MS
        }
        if (!lifted && timeMs >= durationMs) {
            press.tickUntil(durationMs).forEach(::send)
            val finger = path.liftOffset
            send(press.onUp(finger.xDp, finger.yDp, durationMs))
            lifted = true
        }
        _finger.value = path.fingerAt(timeMs)
    }

    private fun send(input: GestureEventType?) {
        if (input != null) onInput(row, col, input)
    }
}
