package io.scottmckenzie.brick.savedconfig

import android.content.Context
import io.scottmckenzie.brick.savedconfig.impl.DefaultConfigFile
import io.scottmckenzie.brick.storage.FileStorageAndroid
import io.scottmckenzie.brick.storage.KeyValueStorageAndroid

object SavedConfigsAndroid {
    private var instance: SavedConfigs? = null

    @Synchronized
    fun get(context: Context): SavedConfigs =
        instance ?: create(context.applicationContext).also { instance = it }

    private fun create(app: Context) = SavedConfigs(
        fileStorage = FileStorageAndroid(app),
        keyValueStorage = KeyValueStorageAndroid(app),
        readDefault = DefaultConfigFile::read,
    )
}
