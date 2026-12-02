package io.scottmckenzie.brick.orientation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import io.scottmckenzie.brick.config.OrientationType


private const val LANDSCAPE_MIN_RATIO = 1.25f

actual object ScreenOrientation {
    // Null while the window has no size yet.
    @Composable
    actual fun current(): OrientationType? {
        val window = LocalWindowInfo.current.containerSize
        if (window.width == 0 || window.height == 0) return null
        return if (window.width > window.height * LANDSCAPE_MIN_RATIO) {
            OrientationType.LANDSCAPE
        } else {
            OrientationType.PORTRAIT
        }
    }
}
