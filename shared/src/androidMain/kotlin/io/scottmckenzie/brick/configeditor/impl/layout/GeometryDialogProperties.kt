package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.ui.window.DialogProperties

internal actual fun geometryDialogProperties() =
    DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
