package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.impl.ConfigText
import io.scottmckenzie.brick.savedconfig.impl.ConfigTextReadType

// Loads the config a keyboard shows from [savedConfigs].
class ConfigLoader(private val savedConfigs: SavedConfigs) {
    private var loaded: ConfigLoadResultType.Loaded? = null
    private var loadedVersion: ConfigVersionType? = null

    // The current config with its saved sizes, or the default one when the
    // current one fails to load, parse or resolve. The same config as last
    // time, with no notices, while neither the config nor the saved sizes
    // have changed. The default config given in place of a bad one is never
    // kept, so every load that falls back reports it.
    suspend fun load(): ConfigLoadResultType {
        val version = savedConfigs.currentVersion()
        val last = loaded
        if (last != null && version == loadedVersion) return last.copy(notices = emptyList())

        val result = when (val read = readCurrent()) {
            is ConfigLoadResultType.Loaded -> withSavedSizes(read)
            is ConfigLoadResultType.Failed -> return when (val default = fallBack(read.message)) {
                is ConfigLoadResultType.Loaded -> withSavedSizes(default)
                is ConfigLoadResultType.Failed -> default
            }
        }
        loaded = result
        loadedVersion = version
        return result
    }

    // The config load() would give, without its saved sizes. Read again on
    // every call.
    suspend fun loadWithoutSavedSizes(): ConfigLoadResultType =
        when (val read = readCurrent()) {
            is ConfigLoadResultType.Loaded -> read
            is ConfigLoadResultType.Failed -> fallBack(read.message)
        }

    suspend fun loadDefault(): ConfigLoadResultType =
        when (val default = savedConfigs.loadDefault()) {
            is DefaultConfigTextResultType.Found -> when (val read = ConfigText.read(default.text)) {
                is ConfigTextReadType.Read ->
                    ConfigLoadResultType.Loaded(read.config, ConfigSourceType.Default, notices = emptyList())
                is ConfigTextReadType.Failed -> ConfigLoadResultType.Failed(
                    DisplayText.Resource(Strings.saved_config_default_invalid, listOf(read.message)),
                )
            }
            is DefaultConfigTextResultType.Failed -> ConfigLoadResultType.Failed(default.message)
        }

    // The current config without saved sizes. Failed when the current config
    // can't be used, with no fallback to the default.
    private suspend fun readCurrent(): ConfigLoadResultType =
        when (val current = savedConfigs.loadCurrent()) {
            is CurrentConfigResultType.Found -> when (val read = ConfigText.read(current.text)) {
                is ConfigTextReadType.Read -> ConfigLoadResultType.Loaded(read.config, current.source, notices = emptyList())
                is ConfigTextReadType.Failed -> ConfigLoadResultType.Failed(read.message)
            }
            is CurrentConfigResultType.Failed -> ConfigLoadResultType.Failed(current.message)
        }

    private suspend fun withSavedSizes(loaded: ConfigLoadResultType.Loaded): ConfigLoadResultType.Loaded {
        val applied = savedConfigs.applySavedSizes(loaded.source, loaded.config)
        return loaded.copy(config = applied.config, notices = loaded.notices + listOfNotNull(applied.notice))
    }

    private suspend fun fallBack(reason: DisplayText): ConfigLoadResultType =
        when (val default = loadDefault()) {
            is ConfigLoadResultType.Loaded -> default.copy(
                notices = listOf(DisplayText.Resource(Strings.saved_config_load_fallback, listOf(reason))),
            )
            is ConfigLoadResultType.Failed -> default
        }
}
