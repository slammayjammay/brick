package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow

// One layout, main, whose one key types "m". For a keyboard that needs a
// config but not a particular one.
val ONE_KEY_CONFIG: ConfigType = parseAndResolveOrThrow("""
    [layouts.main.cells.r0c0]
    center = "m"
""")
