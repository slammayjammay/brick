package io.scottmckenzie.brick.savedconfig.impl

import io.scottmckenzie.brick.config.ConfigResolveResultType
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.ConfigParseResultType
import io.scottmckenzie.brick.configtoml.ConfigToml

// Turns a saved config's text into the config it describes.
internal object ConfigText {
    fun read(text: String): ConfigTextReadType =
        when (val parsed = ConfigToml.parse(text)) {
            is ConfigParseResultType.Failed -> ConfigTextReadType.Failed(parsed.message)
            is ConfigParseResultType.Parsed -> when (val resolved = ConfigResolver.resolve(parsed.config)) {
                is ConfigResolveResultType.Resolved -> ConfigTextReadType.Read(resolved.config)
                is ConfigResolveResultType.Failed -> ConfigTextReadType.Failed(ConfigToml.problemText(resolved.problem))
            }
        }
}
