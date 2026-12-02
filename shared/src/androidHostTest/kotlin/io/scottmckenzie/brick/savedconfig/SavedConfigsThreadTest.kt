package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.storage.FileListResultType
import io.scottmckenzie.brick.storage.FileStorage
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TIMEOUT_SECONDS = 5L

class SavedConfigsThreadTest {
    @Test fun `blocking the main thread on the lock does not freeze a holder that started there`() {
        val listing = CompletableDeferred<Unit>()
        val finishListing = CompletableDeferred<Unit>()
        val fileStorage = object : FileStorage by FileStorageFake() {
            override suspend fun list(): FileListResultType {
                listing.complete(Unit)
                finishListing.await()
                return FileListResultType.Found(emptyList())
            }
        }
        val configs = SavedConfigs(
            fileStorage,
            KeyValueStorageFake(),
            readDefault = { DefaultConfigTextResultType.Found("default") },
        )
        val mainThread = Executors.newSingleThreadExecutor { Thread(it).apply { isDaemon = true } }
        try {
            // The companion: holds the lock while suspended in a storage call.
            val companion = CoroutineScope(mainThread.asCoroutineDispatcher()).async { configs.list() }
            runBlocking { withTimeout(TIMEOUT_SECONDS * 1000) { listing.await() } }

            // The system keyboard: blocks the main thread until it has the lock.
            val keyboard = mainThread.submit<ActiveNameResultType> {
                runBlocking {
                    finishListing.complete(Unit)
                    configs.active()
                }
            }

            assertEquals(
                ActiveNameResultType.Found(ActiveConfigType.Default),
                keyboard.get(TIMEOUT_SECONDS, TimeUnit.SECONDS),
            )
            assertEquals(
                ConfigListResultType.Found(emptyList()),
                runBlocking { withTimeout(TIMEOUT_SECONDS * 1000) { companion.await() } },
            )
        } finally {
            mainThread.shutdownNow()
        }
    }
}
