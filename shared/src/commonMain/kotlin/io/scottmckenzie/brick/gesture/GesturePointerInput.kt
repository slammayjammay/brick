package io.scottmckenzie.brick.gesture

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlinx.coroutines.coroutineScope


internal suspend fun PointerInputScope.detectGestures(
    newPress: () -> GesturePress,
    onInput: (GestureEventType) -> Unit,
) {
    while (true) {
        var press: GesturePress? = null
        try {
            coroutineScope {
                val scope = this
                awaitPointerEventScope {
                    val down = awaitFirstDown().also { it.consume() }
                    val logic = newPress().also { press = it }
                    val timer = GestureTimer(scope, logic, onInput)
                    logic.onDown(down.position.x / density, down.position.y / density, down.uptimeMillis)?.let(onInput)
                    timer.reschedule(down.uptimeMillis)

                    var ended = false
                    while (!ended) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        // Read before the consume() below, which sets the same flag.
                        val takenAway = change?.isConsumed == true
                        change?.consume()
                        val input = when {
                            change == null || takenAway -> logic.onCancel()
                            change.pressed -> logic.onMove(change.position.x / density, change.position.y / density, change.uptimeMillis)
                            else -> logic.onUp(change.position.x / density, change.position.y / density, change.uptimeMillis)
                        }
                        ended = input is GestureEventType.Released || input is GestureEventType.Cancelled
                        input?.let(onInput)
                        if (!ended && change != null) timer.reschedule(change.uptimeMillis)
                    }
                    timer.cancel()
                }
            }
        } finally {
            press?.onCancel()?.let(onInput)
        }
    }
}
