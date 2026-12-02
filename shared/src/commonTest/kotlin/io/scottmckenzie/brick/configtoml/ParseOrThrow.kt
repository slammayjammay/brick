package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.resolveOrThrow
import io.scottmckenzie.brick.localization.flat

// [toml] parsed. Throws with the reason when it does not parse, which fails the
// test unless the test expects it.
fun parseOrThrow(toml: String): PartialConfigType = when (val parsed = ConfigToml.parse(toml)) {
    is ConfigParseResultType.Parsed -> parsed.config
    is ConfigParseResultType.Failed -> throw IllegalArgumentException(parsed.message.flat())
}

// [toml] parsed and resolved. Throws like parseOrThrow when either step fails.
fun parseAndResolveOrThrow(toml: String): ConfigType = resolveOrThrow(parseOrThrow(toml))
