package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.savedconfig.impl.DefaultConfigFile
import io.scottmckenzie.brick.storage.FileStorageIos
import io.scottmckenzie.brick.storage.KeyValueStorageIos

object SavedConfigsIos {
    private val instance: SavedConfigs by lazy {
        SavedConfigs(
            fileStorage = FileStorageIos(),
            keyValueStorage = KeyValueStorageIos(),
            readDefault = DefaultConfigFile::read,
        )
    }

    fun get(): SavedConfigs = instance
}
