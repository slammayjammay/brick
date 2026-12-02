package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.impl.ConfigText
import io.scottmckenzie.brick.savedconfig.impl.ConfigTextReadType
import io.scottmckenzie.brick.savedconfig.impl.SavedSizes
import io.scottmckenzie.brick.savedconfig.impl.SavedSizesAppliedType
import io.scottmckenzie.brick.storage.FileDeleteResultType
import io.scottmckenzie.brick.storage.FileStorage
import io.scottmckenzie.brick.storage.FileInfoResultType
import io.scottmckenzie.brick.storage.FileListResultType
import io.scottmckenzie.brick.storage.FileReadResultType
import io.scottmckenzie.brick.storage.FileWriteResultType
import io.scottmckenzie.brick.storage.KeyValueStorage
import io.scottmckenzie.brick.storage.StoreGetResultType
import io.scottmckenzie.brick.storage.StoreWriteResultType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val USER_PREFIX = "user-"
private const val EXTENSION = ".toml"
private const val PREVIEW_FILE = "preview.toml"
private const val MAX_NAME_LENGTH = 64

// Holds the file name of the active saved config; absent means the default.
private const val ACTIVE_KEY = "savedconfig.active"

// Present while the preview should be shown instead of the active config.
private const val PREVIEW_KEY = "savedconfig.preview"

private fun fileName(name: String) = "$USER_PREFIX$name$EXTENSION"

private fun displayName(fileName: String) = fileName.removePrefix(USER_PREFIX).removeSuffix(EXTENSION)

private fun isUserFile(fileName: String) =
    fileName.startsWith(USER_PREFIX) && fileName.endsWith(EXTENSION) &&
        fileName.length > USER_PREFIX.length + EXTENSION.length

// Only the file name of a saved config is a valid active key; anything else
// would be read as a file name of its own.
private fun isActiveKey(value: String) = value == fileName(cleanName(displayName(value)))

private fun cleanName(raw: String): String {
    val cleaned = raw.trim().removeSuffix(EXTENSION)
        .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        .take(MAX_NAME_LENGTH)
    return cleaned.ifBlank { SavedConfigs.DEFAULT_NAME }
}

private fun tooLarge(name: String) =
    DisplayText.Resource(Strings.saved_config_too_large, listOf(name, SavedConfigs.MAX_BYTES / 1024))

// Name arguments are cleaned before use, so any text is accepted as a name.
class SavedConfigs(
    private val fileStorage: FileStorage,
    private val keyValueStorage: KeyValueStorage,
    private val readDefault: suspend () -> DefaultConfigTextResultType,
) {
    // Keeps each operation's steps from interleaving with another's.
    private val mutex = Mutex()

    private val savedSizes = SavedSizes(keyValueStorage)

    companion object {
        const val MAX_BYTES = 512 * 1024
        const val DEFAULT_NAME = "custom_config"
    }

    suspend fun loadDefault(): DefaultConfigTextResultType = readDefault()

    suspend fun loadActive(): ActiveConfigResultType = locked { loadActiveUnlocked() }

    suspend fun active(): ActiveNameResultType = locked {
        when (val stored = keyValueStorage.get(ACTIVE_KEY)) {
            is StoreGetResultType.Found ->
                if (isActiveKey(stored.value)) {
                    ActiveNameResultType.Found(ActiveConfigType.Saved(displayName(stored.value)))
                } else {
                    when (val reset = setActiveUnlocked(null)) {
                        ConfigWriteResultType.Success -> ActiveNameResultType.ResetToDefault(
                            DisplayText.Resource(Strings.saved_config_active_reset),
                        )
                        is ConfigWriteResultType.Failed -> ActiveNameResultType.Failed(reset.message)
                    }
                }
            StoreGetResultType.Missing -> ActiveNameResultType.Found(ActiveConfigType.Default)
            is StoreGetResultType.Failed -> ActiveNameResultType.Failed(stored.message)
        }
    }

    suspend fun load(name: String): ConfigReadResultType = locked {
        val clean = cleanName(name)
        readConfig(fileName(clean), clean)
    }


    suspend fun save(name: String, text: String): ConfigSaveResultType = locked { saveUnlocked(name, text) }

    suspend fun saveAsActive(name: String, text: String): ConfigSaveResultType = locked {
        val saved = saveUnlocked(name, text)
        if (saved !is ConfigSaveResultType.Saved) return@locked saved
        when (val set = setActiveUnlocked(saved.name)) {
            ConfigWriteResultType.Success -> saved
            is ConfigWriteResultType.Failed -> ConfigSaveResultType.Failed(set.message)
        }
    }


    // Null makes the default active. A saved config must already exist.
    suspend fun setActive(name: String?): ConfigWriteResultType = locked {
        setActiveUnlocked(name?.let(::cleanName))
    }

    suspend fun list(): ConfigListResultType = locked {
        when (val list = fileStorage.list()) {
            is FileListResultType.Found -> ConfigListResultType.Found(
                list.names.filter(::isUserFile).map(::displayName).sorted(),
            )
            is FileListResultType.Failed -> ConfigListResultType.Failed(list.message)
        }
    }

    // Deleting the active config makes the default active.
    suspend fun delete(name: String): ConfigWriteResultType = locked {
        val clean = cleanName(name)
        val file = fileName(clean)
        val text = readConfig(file, clean)
        val active = keyValueStorage.get(ACTIVE_KEY)
        if (active is StoreGetResultType.Failed) return@locked ConfigWriteResultType.Failed(active.message)
        if (active is StoreGetResultType.Found && active.value == file) {
            val ended = endPreviewUnlocked()
            if (ended is ConfigWriteResultType.Failed) return@locked ended
            val cleared = keyValueStorage.remove(ACTIVE_KEY)
            if (cleared is StoreWriteResultType.Failed) return@locked ConfigWriteResultType.Failed(cleared.message)
        }
        val deleted = deleteFile(file)
        if (deleted is ConfigWriteResultType.Failed) return@locked deleted
        deleteAllSizes(ConfigSourceType.Saved(clean), text)
    }

    suspend fun setPreview(text: String): ConfigWriteResultType = locked {
        if (text.encodeToByteArray().size > MAX_BYTES) {
            return@locked ConfigWriteResultType.Failed(
                DisplayText.Resource(Strings.saved_config_preview_too_large, listOf(MAX_BYTES / 1024)),
            )
        }
        val old = readConfig(PREVIEW_FILE, "preview")
        val written = fileStorage.write(PREVIEW_FILE, text)
        if (written is FileWriteResultType.Failed) return@locked ConfigWriteResultType.Failed(written.message)
        val flagged = keyValueStorage.set(PREVIEW_KEY, "true")
        if (flagged is StoreWriteResultType.Failed) return@locked ConfigWriteResultType.Failed(flagged.message)
        deleteStaleSizes(ConfigSourceType.Preview, old, text)
    }

    suspend fun clearPreview(): ConfigWriteResultType = locked { endPreviewUnlocked() }

    // The preview while one is set, otherwise the active config.
    suspend fun loadCurrent(): CurrentConfigResultType = locked {
        val previewing = keyValueStorage.get(PREVIEW_KEY)
        if (previewing is StoreGetResultType.Failed) return@locked CurrentConfigResultType.Failed(previewing.message)
        if (previewing is StoreGetResultType.Found) {
            return@locked when (val preview = readConfig(PREVIEW_FILE, "preview")) {
                is ConfigReadResultType.Found -> CurrentConfigResultType.Found(ConfigSourceType.Preview, preview.text)
                ConfigReadResultType.Missing ->
                    CurrentConfigResultType.Failed(DisplayText.Resource(Strings.saved_config_preview_missing))
                is ConfigReadResultType.Failed -> CurrentConfigResultType.Failed(preview.message)
            }
        }
        when (val active = loadActiveUnlocked()) {
            is ActiveConfigResultType.Found -> CurrentConfigResultType.Found(
                when (val source = active.active) {
                    ActiveConfigType.Default -> ConfigSourceType.Default
                    is ActiveConfigType.Saved -> ConfigSourceType.Saved(source.name)
                },
                active.text,
            )
            is ActiveConfigResultType.Failed -> CurrentConfigResultType.Failed(active.message)
        }
    }

    // Changes whenever what loadCurrent() returns, or the saved sizes, may
    // have changed.
    suspend fun currentVersion(): ConfigVersionType = locked {
        val config = currentConfigVersionUnlocked() ?: return@locked ConfigVersionType("failed")
        val sizes = savedSizes.version() ?: return@locked ConfigVersionType("failed")
        ConfigVersionType("$config:sizes:$sizes")
    }

    // Null when the store can't be read.
    private suspend fun currentConfigVersionUnlocked(): String? {
        when (val previewing = keyValueStorage.get(PREVIEW_KEY)) {
            is StoreGetResultType.Found -> return "preview:${fileVersion(PREVIEW_FILE)}"
            StoreGetResultType.Missing -> {}
            is StoreGetResultType.Failed -> return null
        }
        return when (val active = keyValueStorage.get(ACTIVE_KEY)) {
            is StoreGetResultType.Found -> "saved:${active.value}:${fileVersion(active.value)}"
            StoreGetResultType.Missing -> "default"
            is StoreGetResultType.Failed -> null
        }
    }

    // [config] with the sizes saved for [source] in place of its own.
    internal suspend fun applySavedSizes(source: ConfigSourceType, config: ConfigType): SavedSizesAppliedType =
        locked { savedSizes.applyTo(sizesOwner(source), config) }

    // Saves a size made with the resizer for [layoutName] in [source]. A null
    // [orientation] is the layouts with no orientation override applied.
    suspend fun saveSize(
        source: ConfigSourceType,
        orientation: OrientationType?,
        layoutName: String,
        geometry: GeometryType,
        gridWeights: GridWeightsType,
    ): ConfigWriteResultType = locked {
        savedSizes.save(sizesOwner(source), orientation, layoutName, geometry, gridWeights).toConfigWriteResult()
    }

    suspend fun deleteSize(
        source: ConfigSourceType,
        orientation: OrientationType?,
        layoutName: String,
    ): ConfigWriteResultType = locked {
        savedSizes.delete(sizesOwner(source), orientation, layoutName).toConfigWriteResult()
    }

    // Off the caller's thread: the system keyboard blocks the main thread
    // while it waits for the lock, so a holder that resumes on the main
    // thread would never release it.
    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { mutex.withLock { block() } }

    // Names [source] in saved size keys. File names keep a saved config
    // named "preview" or "default" apart from the preview and the default.
    private fun sizesOwner(source: ConfigSourceType): String = when (source) {
        ConfigSourceType.Default -> "default"
        ConfigSourceType.Preview -> "preview"
        is ConfigSourceType.Saved -> fileName(cleanName(source.name))
    }


    // Once [source]'s text has changed from [old] to [newText], deletes the
    // sizes saved for the layouts the change resizes or removes. With no old
    // text, deletes them for every layout, since they are left from an
    // earlier config with the same name. Deletes nothing when either text
    // can't be read.
    private suspend fun deleteStaleSizes(
        source: ConfigSourceType,
        old: ConfigReadResultType,
        newText: String,
    ): ConfigWriteResultType {
        val new = ConfigText.read(newText) as? ConfigTextReadType.Read ?: return ConfigWriteResultType.Success
        val deleted = when (old) {
            is ConfigReadResultType.Found -> when (val oldRead = ConfigText.read(old.text)) {
                is ConfigTextReadType.Read -> savedSizes.deleteChanged(sizesOwner(source), oldRead.config, new.config)
                is ConfigTextReadType.Failed -> return ConfigWriteResultType.Success
            }
            ConfigReadResultType.Missing -> savedSizes.deleteAll(sizesOwner(source), new.config)
            is ConfigReadResultType.Failed -> return ConfigWriteResultType.Success
        }
        return deleted.toConfigWriteResult()
    }

    // Once [source]'s [text] has ended, deletes the sizes saved for every
    // layout in it. Deletes nothing when it can't be read.
    private suspend fun deleteAllSizes(source: ConfigSourceType, text: ConfigReadResultType): ConfigWriteResultType {
        val found = text as? ConfigReadResultType.Found ?: return ConfigWriteResultType.Success
        val read = ConfigText.read(found.text) as? ConfigTextReadType.Read ?: return ConfigWriteResultType.Success
        return savedSizes.deleteAll(sizesOwner(source), read.config).toConfigWriteResult()
    }

    private suspend fun loadActiveUnlocked(): ActiveConfigResultType {
        val file = when (val stored = keyValueStorage.get(ACTIVE_KEY)) {
            is StoreGetResultType.Found ->
                if (isActiveKey(stored.value)) stored.value else return ActiveConfigResultType.Failed(
                    DisplayText.Resource(Strings.saved_config_active_invalid),
                )
            StoreGetResultType.Missing -> return when (val default = readDefault()) {
                is DefaultConfigTextResultType.Found -> ActiveConfigResultType.Found(ActiveConfigType.Default, default.text)
                is DefaultConfigTextResultType.Failed -> ActiveConfigResultType.Failed(default.message)
            }
            is StoreGetResultType.Failed -> return ActiveConfigResultType.Failed(stored.message)
        }
        val name = displayName(file)
        return when (val read = readConfig(file, name)) {
            is ConfigReadResultType.Found -> ActiveConfigResultType.Found(ActiveConfigType.Saved(name), read.text)
            ConfigReadResultType.Missing -> ActiveConfigResultType.Failed(
                DisplayText.Resource(Strings.saved_config_active_missing, listOf(name)),
            )
            is ConfigReadResultType.Failed -> ActiveConfigResultType.Failed(read.message)
        }
    }

    private suspend fun saveUnlocked(rawName: String, text: String): ConfigSaveResultType {
        val name = cleanName(rawName)
        if (text.encodeToByteArray().size > MAX_BYTES) return ConfigSaveResultType.Failed(tooLarge(name))
        val old = readConfig(fileName(name), name)
        val write = fileStorage.write(fileName(name), text)
        if (write is FileWriteResultType.Failed) return ConfigSaveResultType.Failed(write.message)
        val sizesDeleted = deleteStaleSizes(ConfigSourceType.Saved(name), old, text)
        if (sizesDeleted is ConfigWriteResultType.Failed) return ConfigSaveResultType.Failed(sizesDeleted.message)
        return ConfigSaveResultType.Saved(name)
    }

    // [name] must already be clean.
    private suspend fun setActiveUnlocked(name: String?): ConfigWriteResultType {
        if (name == null) {
            val ended = endPreviewUnlocked()
            if (ended is ConfigWriteResultType.Failed) return ended
            return keyValueStorage.remove(ACTIVE_KEY).toConfigWriteResult()
        }
        when (val info = fileStorage.info(fileName(name))) {
            is FileInfoResultType.Found -> {}
            FileInfoResultType.Missing -> return ConfigWriteResultType.Failed(
                DisplayText.Resource(Strings.saved_config_name_missing, listOf(name)),
            )
            is FileInfoResultType.Failed -> return ConfigWriteResultType.Failed(info.message)
        }
        val ended = endPreviewUnlocked()
        if (ended is ConfigWriteResultType.Failed) return ended
        return keyValueStorage.set(ACTIVE_KEY, fileName(name)).toConfigWriteResult()
    }

    private suspend fun endPreviewUnlocked(): ConfigWriteResultType {
        val text = readConfig(PREVIEW_FILE, "preview")
        val cleared = keyValueStorage.remove(PREVIEW_KEY)
        if (cleared is StoreWriteResultType.Failed) return ConfigWriteResultType.Failed(cleared.message)
        val deleted = deleteFile(PREVIEW_FILE)
        if (deleted is ConfigWriteResultType.Failed) return deleted
        return deleteAllSizes(ConfigSourceType.Preview, text)
    }

    private suspend fun readConfig(fileName: String, name: String): ConfigReadResultType {
        when (val info = fileStorage.info(fileName)) {
            is FileInfoResultType.Found ->
                if (info.info.sizeBytes > MAX_BYTES) return ConfigReadResultType.Failed(tooLarge(name))
            FileInfoResultType.Missing -> return ConfigReadResultType.Missing
            is FileInfoResultType.Failed -> return ConfigReadResultType.Failed(info.message)
        }
        return when (val read = fileStorage.read(fileName)) {
            is FileReadResultType.Found -> ConfigReadResultType.Found(read.contents)
            FileReadResultType.Missing -> ConfigReadResultType.Missing
            is FileReadResultType.Failed -> ConfigReadResultType.Failed(read.message)
        }
    }

    private suspend fun deleteFile(fileName: String): ConfigWriteResultType = when (val delete = fileStorage.delete(fileName)) {
        FileDeleteResultType.Deleted, FileDeleteResultType.Missing -> ConfigWriteResultType.Success
        is FileDeleteResultType.Failed -> ConfigWriteResultType.Failed(delete.message)
    }

    private suspend fun fileVersion(fileName: String): String = when (val info = fileStorage.info(fileName)) {
        is FileInfoResultType.Found -> "${info.info.sizeBytes}:${info.info.lastModifiedMillis}"
        FileInfoResultType.Missing -> "missing"
        is FileInfoResultType.Failed -> "failed"
    }
}

private fun StoreWriteResultType.toConfigWriteResult(): ConfigWriteResultType = when (this) {
    StoreWriteResultType.Success -> ConfigWriteResultType.Success
    is StoreWriteResultType.Failed -> ConfigWriteResultType.Failed(message)
}
