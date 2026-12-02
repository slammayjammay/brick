package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.config.resolveOrThrow
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow

// [layout] resolved with no global config.
internal fun resolvedLayout(layout: PartialLayoutType): LayoutType =
    resolveOrThrow(PartialConfigType(PartialLayoutConfigType(), listOf(layout))).layouts.single()

// One layout, main, whose one key types "m". For a keyboard that needs a
// config but not a particular one.
internal val ONE_KEY_CONFIG: ConfigType = parseAndResolveOrThrow("""
    [layouts.main.cells.r0c0]
    center = "m"
""")
