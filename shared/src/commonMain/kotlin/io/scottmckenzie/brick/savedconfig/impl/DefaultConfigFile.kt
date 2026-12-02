package io.scottmckenzie.brick.savedconfig.impl

import io.scottmckenzie.brick.appresources.Res
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import org.jetbrains.compose.resources.MissingResourceException

// The config.toml the app ships.
object DefaultConfigFile {
    suspend fun read(): DefaultConfigTextResultType = try {
        DefaultConfigTextResultType.Found(Res.readBytes("files/config.toml").decodeToString())
    } catch (_: MissingResourceException) {
        DefaultConfigTextResultType.Failed(DisplayText.Resource(Strings.saved_config_default_missing))
    }
}
