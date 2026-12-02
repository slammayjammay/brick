package io.scottmckenzie.brick.storage

interface KeyValueStorage {
    suspend fun get(key: String): StoreGetResultType
    suspend fun set(key: String, value: String): StoreWriteResultType
    suspend fun remove(key: String): StoreWriteResultType
}
