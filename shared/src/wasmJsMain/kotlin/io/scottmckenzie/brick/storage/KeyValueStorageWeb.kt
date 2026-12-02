@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlinx.browser.localStorage
import kotlin.js.ExperimentalWasmJsInterop

// Each key is one browser storage entry: this prefix plus the key.
private const val PREFIX = "storage-keyvalue-"

class KeyValueStorageWeb : KeyValueStorage {

    override suspend fun get(key: String): StoreGetResultType = guarded(StoreGetResultType::Failed) {
        localStorage.getItem(PREFIX + key)?.let { StoreGetResultType.Found(it) } ?: StoreGetResultType.Missing
    }

    override suspend fun set(key: String, value: String): StoreWriteResultType = guarded(StoreWriteResultType::Failed) {
        localStorage.setItem(PREFIX + key, value)
        StoreWriteResultType.Success
    }

    override suspend fun remove(key: String): StoreWriteResultType = guarded(StoreWriteResultType::Failed) {
        localStorage.removeItem(PREFIX + key)
        StoreWriteResultType.Success
    }
}

// Browser storage throws when it is blocked or full.
private inline fun <T> guarded(fail: (DisplayText) -> T, block: () -> T): T = try {
    block()
} catch (e: JsException) {
    fail(DisplayText.Resource(Strings.storage_error, listOf(DisplayText.Plain(e.toString()))))
}
