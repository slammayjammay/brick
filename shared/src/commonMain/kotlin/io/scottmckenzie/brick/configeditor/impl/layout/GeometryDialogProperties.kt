package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.ui.window.DialogProperties

// On Android the dialog draws under the system bars, like the keyboard window.
internal expect fun geometryDialogProperties(): DialogProperties
