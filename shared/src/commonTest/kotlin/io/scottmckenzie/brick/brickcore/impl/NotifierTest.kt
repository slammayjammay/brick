package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.brickcore.NotifierType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

// The last value the notifier reported through its onChange callback.
private class Shown {
    var value: NotifierType? = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotifierTest {

    @Test fun `notify shows message immediately before time advance`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("msg"), 1000)
        assertEquals("msg", shown.value?.message?.flat())
    }

    @Test fun `message clears after timeout`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("msg"), 1000)
        advanceTimeBy(1001)
        assertNull(shown.value)
    }

    @Test fun `two queued messages drain in sequence`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("first"), 1000)
        notifier.notify(DisplayText.Plain("second"), 500)
        assertEquals("first", shown.value?.message?.flat())
        advanceTimeBy(1001)
        assertEquals("second", shown.value?.message?.flat())
        advanceTimeBy(501)
        assertNull(shown.value)
    }

    @Test fun `two identical messages produce distinct ids`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("same"), 1000)
        val first = shown.value!!
        advanceTimeBy(1001)
        notifier.notify(DisplayText.Plain("same"), 1000)
        val second = shown.value!!
        assertEquals("same", first.message.flat())
        assertEquals("same", second.message.flat())
        assertNotEquals(first.id, second.id)
    }

    @Test fun `clear when idle leaves value null without error`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.clear()
        assertNull(shown.value)
    }

    @Test fun `clear while draining cancels immediately`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("msg"), 5000)
        assertEquals("msg", shown.value?.message?.flat())
        notifier.clear()
        assertNull(shown.value)
    }

    @Test fun `notify after clear starts fresh drain`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("first"), 5000)
        notifier.clear()
        notifier.notify(DisplayText.Plain("second"), 1000)
        assertEquals("second", shown.value?.message?.flat())
        advanceTimeBy(1001)
        assertNull(shown.value)
    }

    @Test fun `three messages drain in FIFO order`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("a"), 100)
        notifier.notify(DisplayText.Plain("b"), 100)
        notifier.notify(DisplayText.Plain("c"), 100)
        assertEquals("a", shown.value?.message?.flat())
        advanceTimeBy(101)
        assertEquals("b", shown.value?.message?.flat())
        advanceTimeBy(101)
        assertEquals("c", shown.value?.message?.flat())
        advanceTimeBy(101)
        assertNull(shown.value)
    }

    @Test fun `dismissing shows the next message`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("first"), 1000)
        notifier.notify(DisplayText.Plain("second"), 1000)
        notifier.dismiss(shown.value!!.id)
        assertEquals("second", shown.value?.message?.flat())
    }

    @Test fun `dismissing the last message clears it`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("only"), 1000)
        notifier.dismiss(shown.value!!.id)
        assertNull(shown.value)
    }

    @Test fun `the message after a dismissal gets its full timeout`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("first"), 1000)
        notifier.notify(DisplayText.Plain("second"), 1000)
        advanceTimeBy(900)
        notifier.dismiss(shown.value!!.id)
        advanceTimeBy(900)
        assertEquals("second", shown.value?.message?.flat())
        advanceTimeBy(101)
        assertNull(shown.value)
    }

    @Test fun `dismissing with a stale id leaves the shown message`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("first"), 1000)
        val staleId = shown.value!!.id
        notifier.notify(DisplayText.Plain("second"), 1000)
        notifier.dismiss(staleId)
        assertEquals("second", shown.value?.message?.flat())
        notifier.dismiss(staleId)
        assertEquals("second", shown.value?.message?.flat())
    }

    @Test fun `dismissing when nothing is shown does nothing`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.dismiss(0)
        notifier.notify(DisplayText.Plain("msg"), 1000)
        assertEquals("msg", shown.value?.message?.flat())
    }

    @Test fun `dismissing skips every queued message directly behind with the same text`() =
        runTest(UnconfinedTestDispatcher()) {
            val shown = Shown()
            val notifier = Notifier(this) { shown.value = it }
            notifier.notify(DisplayText.Plain("same"), 1000)
            notifier.notify(DisplayText.Plain("same"), 1000)
            notifier.notify(DisplayText.Plain("same"), 1000)
            notifier.notify(DisplayText.Plain("other"), 1000)
            notifier.dismiss(shown.value!!.id)
            assertEquals("other", shown.value?.message?.flat())
        }

    @Test fun `a timeout skips queued messages with the same text`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("same"), 1000)
        notifier.notify(DisplayText.Plain("same"), 1000)
        notifier.notify(DisplayText.Plain("other"), 1000)
        advanceTimeBy(1001)
        assertEquals("other", shown.value?.message?.flat())
    }

    @Test fun `a message that is not directly behind is not skipped`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("a"), 1000)
        notifier.notify(DisplayText.Plain("b"), 1000)
        notifier.notify(DisplayText.Plain("a"), 1000)
        notifier.dismiss(shown.value!!.id)
        assertEquals("b", shown.value?.message?.flat())
        notifier.dismiss(shown.value!!.id)
        assertEquals("a", shown.value?.message?.flat())
    }

    @Test fun `a message notified after the dismissal is shown`() = runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("same"), 1000)
        notifier.dismiss(shown.value!!.id)
        notifier.notify(DisplayText.Plain("same"), 1000)
        assertEquals("same", shown.value?.message?.flat())
    }

    @Test fun `each message uses its own timeout independently`()= runTest(UnconfinedTestDispatcher()) {
        val shown = Shown()
        val notifier = Notifier(this) { shown.value = it }
        notifier.notify(DisplayText.Plain("short"), 500)
        notifier.notify(DisplayText.Plain("long"), 2000)
        advanceTimeBy(501)
        assertEquals("long", shown.value?.message?.flat())
        advanceTimeBy(2001)
        assertNull(shown.value)
    }
}
