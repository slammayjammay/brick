package io.scottmckenzie.brick.config

// [layout] resolved with no global config, the way the keyboard resolves a
// config it loads.
fun resolvedLayout(layout: PartialLayoutType): LayoutType =
    resolveOrThrow(PartialConfigType(PartialLayoutConfigType(), listOf(layout))).layouts.single()

// A layout config with every value at its default.
fun defaultLayoutConfig(): LayoutConfigType =
    resolvedLayout(PartialLayoutType(name = "default", cells = listOf(listOf(PartialKeyCellType())))).config
