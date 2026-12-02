package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.OrientationType

// The config file's table names, and the paths built from them.
internal object TomlPaths {
    const val RULES_PARENT = "config"
    const val RULES = "on_host_field_detect"
    const val GLOBAL = "global"
    const val GLOBAL_CONFIG = "layouts_config"
    const val GLOBAL_CONFIG_WHEN = "layouts_config_when"
    const val LAYOUTS = "layouts"
    const val LAYOUT_CONFIG = "config"
    const val LAYOUT_CONFIG_WHEN = "config_when"
    const val BUFFER = "buffer"
    const val CELLS = "cells"

    const val RULES_PATH = "$RULES_PARENT.$RULES"

    fun child(parent: String, key: String): String =
        if (parent.isEmpty()) TomlWriter.key(key) else "$parent.${TomlWriter.key(key)}"

    fun orientationKey(orientation: OrientationType): String = when (orientation) {
        OrientationType.PORTRAIT -> "orientation_portrait"
        OrientationType.LANDSCAPE -> "orientation_landscape"
    }

    // Null is the config for every orientation.
    fun globalConfig(orientation: OrientationType?): String =
        orientation?.let { "$GLOBAL.$GLOBAL_CONFIG_WHEN.${orientationKey(it)}" } ?: "$GLOBAL.$GLOBAL_CONFIG"

    fun layout(name: String): String = child(LAYOUTS, name)

    // Null is the config for every orientation.
    fun layoutConfig(name: String, orientation: OrientationType?): String =
        orientation?.let { "${layout(name)}.$LAYOUT_CONFIG_WHEN.${orientationKey(it)}" }
            ?: "${layout(name)}.$LAYOUT_CONFIG"

    fun buffer(layout: String): String = "${layout(layout)}.$BUFFER"

    fun cell(layout: String, cell: CellPositionType): String = "${layout(layout)}.$CELLS.${CellToml.cellKey(cell)}"
}
