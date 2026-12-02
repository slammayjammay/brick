package io.scottmckenzie.brick.tutorial.impl.widget

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DemoConfigTest {

    private val failed = ConfigLoadResultType.Failed(DisplayText.Plain("failed"))

    @Test
    fun loadsOnceWhenAskedWhileLoading() = runTest {
        var loads = 0
        val finish = CompletableDeferred<Unit>()
        val demo = DemoConfig {
            loads++
            finish.await()
            failed
        }
        launch { demo.load() }
        launch { demo.load() }
        runCurrent()
        finish.complete(Unit)
        runCurrent()
        assertEquals(1, loads)
        assertEquals(failed, demo.result)
    }

    @Test
    fun keepsTheResult() = runTest {
        var loads = 0
        val demo = DemoConfig {
            loads++
            failed
        }
        demo.load()
        demo.load()
        assertEquals(1, loads)
    }

    @Test
    fun aCancelledLoadIsTriedAgain() = runTest {
        var loads = 0
        val demo = DemoConfig {
            loads++
            if (loads == 1) awaitCancellation()
            failed
        }
        val first = launch { demo.load() }
        runCurrent()
        first.cancel()
        runCurrent()
        assertNull(demo.result)
        demo.load()
        assertEquals(2, loads)
        assertEquals(failed, demo.result)
    }
}
