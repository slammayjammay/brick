package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.savedconfig.impl.DefaultConfigFile
import io.scottmckenzie.brick.storage.FileStorageWeb
import io.scottmckenzie.brick.storage.KeyValueStorageWeb

object SavedConfigsWeb {
    fun create(): SavedConfigs = SavedConfigs(
        fileStorage = FileStorageWeb(),
        keyValueStorage = KeyValueStorageWeb(),
        readDefault = DefaultConfigFile::read,
    )
}
