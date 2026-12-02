package io.scottmckenzie.brick.storage

import android.content.Context
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class KeyValueStorageAndroid(context: Context) : KeyValueStorage {
    private val prefs = context.getSharedPreferences("storage", Context.MODE_PRIVATE)

    override suspend fun get(key: String): StoreGetResultType = withContext(Dispatchers.IO) {
        val value = prefs.getString(key, null) ?: return@withContext StoreGetResultType.Missing
        StoreGetResultType.Found(value)
    }

    override suspend fun set(key: String, value: String): StoreWriteResultType = withContext(Dispatchers.IO) {
        if (prefs.edit().putString(key, value).commit()) {
            StoreWriteResultType.Success
        } else {
            StoreWriteResultType.Failed(DisplayText.Resource(Strings.storage_save_key_failed, listOf(key)))
        }
    }

    override suspend fun remove(key: String): StoreWriteResultType = withContext(Dispatchers.IO) {
        if (prefs.edit().remove(key).commit()) {
            StoreWriteResultType.Success
        } else {
            StoreWriteResultType.Failed(DisplayText.Resource(Strings.storage_remove_key_failed, listOf(key)))
        }
    }
}
