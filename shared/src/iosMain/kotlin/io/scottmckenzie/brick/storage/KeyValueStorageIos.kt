package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import platform.Foundation.NSUserDefaults

// Values live in the App Group, so the app and the keyboard see the same ones.
// Every call fails when the App Group's folder does not open.
class KeyValueStorageIos : KeyValueStorage {
    private val defaults: NSUserDefaults? by lazy {
        AppGroupIos.id?.let { NSUserDefaults(suiteName = it) }
    }

    override suspend fun get(key: String): StoreGetResultType {
        val defaults = defaults ?: return StoreGetResultType.Failed(AppGroupIos.UNAVAILABLE)
        val value = defaults.stringForKey(key) ?: return StoreGetResultType.Missing
        return StoreGetResultType.Found(value)
    }


    override suspend fun set(key: String, value: String): StoreWriteResultType {
        val defaults = defaults ?: return StoreWriteResultType.Failed(AppGroupIos.UNAVAILABLE)
        defaults.setObject(value, forKey = key)
        return if (defaults.stringForKey(key) == value) {
            StoreWriteResultType.Success
        } else {
            StoreWriteResultType.Failed(DisplayText.Resource(Strings.storage_save_key_failed, listOf(key)))
        }
    }

    override suspend fun remove(key: String): StoreWriteResultType {
        val defaults = defaults ?: return StoreWriteResultType.Failed(AppGroupIos.UNAVAILABLE)
        defaults.removeObjectForKey(key)
        return if (defaults.stringForKey(key) == null) {
            StoreWriteResultType.Success
        } else {
            StoreWriteResultType.Failed(DisplayText.Resource(Strings.storage_remove_key_failed, listOf(key)))
        }
    }
}
