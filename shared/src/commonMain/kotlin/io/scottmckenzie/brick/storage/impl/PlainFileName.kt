package io.scottmckenzie.brick.storage.impl

internal fun isPlainFileName(name: String): Boolean =
    name.isNotEmpty() &&
        name != "." &&
        name != ".." &&
        name.none { it == '/' || it == '\\' || it == '\u0000' }
