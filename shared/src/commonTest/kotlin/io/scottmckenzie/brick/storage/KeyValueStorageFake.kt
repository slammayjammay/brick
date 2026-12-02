package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

internal class KeyValueStorageFake : KeyValueStorage {
    val values = mutableMapOf<String, String>()
    var failReads = false
    var failWrites = false
    val failWritesFor = mutableSetOf<String>()

    override suspend fun get(key: String): StoreGetResultType {
        if (failReads) return StoreGetResultType.Failed(DisplayText.Plain("fake failure"))
        return values[key]?.let { StoreGetResultType.Found(it) } ?: StoreGetResultType.Missing
    }

    override suspend fun set(key: String, value: String): StoreWriteResultType {
        if (failWrites || key in failWritesFor) return StoreWriteResultType.Failed(DisplayText.Plain("fake failure"))
        values[key] = value
        return StoreWriteResultType.Success
    }

    override suspend fun remove(key: String): StoreWriteResultType {
        if (failWrites || key in failWritesFor) return StoreWriteResultType.Failed(DisplayText.Plain("fake failure"))
        values.remove(key)
        return StoreWriteResultType.Success
    }
}
