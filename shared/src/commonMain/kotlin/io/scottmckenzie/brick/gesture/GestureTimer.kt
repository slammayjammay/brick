package io.scottmckenzie.brick.gesture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Wakes [press] when its next hold or repeat is due, since a still finger
// sends no events.
class GestureTimer(
    private val scope: CoroutineScope,
    private val press: GesturePress,
    private val onEvent: (GestureEventType) -> Unit,
) {
    private var job: Job? = null
    private var scheduledDue: Long? = null

    // [nowMs] is the press time of the event [press] last handled.
    fun reschedule(nowMs: Long) {
        val due = press.nextDueAt
        if (due == scheduledDue) return
        job?.cancel()
        scheduledDue = due
        if (due == null) return
        job = scope.launch {
            var fromMs = nowMs
            var next: Long? = due
            while (next != null) {
                delay(next - fromMs)
                press.tickUntil(next).forEach(onEvent)
                fromMs = next
                next = press.nextDueAt
                scheduledDue = next
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        scheduledDue = null
    }
}
