package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.brickcore.NotifierType
import io.scottmckenzie.brick.localization.DisplayText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull


// Queues notifications and shows them one at a time, each until its timeout
// or until it is dismissed. [onChange] reports every change to the shown
// notification (null when nothing is shown), and the owner keeps it.
internal class Notifier(
    private val scope: CoroutineScope,
    private val onChange: (NotifierType?) -> Unit,
) {
    private class Entry(val id: Long, val message: DisplayText, val timeout: Long) {
        val dismissed = CompletableDeferred<Unit>()
    }

    private val queue = ArrayDeque<Entry>()
    private var nextId = 0L
    private var drainJob: Job? = null
    private var shown: Entry? = null

    fun notify(message: DisplayText, timeout: Long) {
        queue.add(Entry(nextId++, message, timeout))
        if (drainJob?.isActive != true) drain()
    }

    // Ends the notification with [id] early. Does nothing when it is no longer
    // the one shown.
    fun dismiss(id: Long) {
        shown?.takeIf { it.id == id }?.dismissed?.complete(Unit)
    }

    fun clear() {
        queue.clear()
        drainJob?.cancel()
        drainJob = null
        shown = null
        onChange(null)
    }

    private fun drain() {
        drainJob = scope.launch {
            while (queue.isNotEmpty()) {
                val entry = queue.removeFirst()
                shown = entry
                onChange(NotifierType(entry.id, entry.message))
                withTimeoutOrNull(entry.timeout) { entry.dismissed.await() }
                while (queue.firstOrNull()?.message == entry.message) queue.removeFirst()
            }
            shown = null
            onChange(null)
        }
    }
}
