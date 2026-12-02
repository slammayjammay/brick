package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.flat

// [config] resolved. Throws with the reason when it does not resolve, which
// fails the test unless the test expects it.
fun resolveOrThrow(config: PartialConfigType): ConfigType = when (val resolved = ConfigResolver.resolve(config)) {
    is ConfigResolveResultType.Resolved -> resolved.config
    is ConfigResolveResultType.Failed -> throw IllegalArgumentException(ConfigToml.problemText(resolved.problem).flat())
}
