package io.scottmckenzie.brick.orientation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import io.scottmckenzie.brick.config.OrientationType

actual object ScreenOrientation {
    // Null while the window has no size yet.
    @Composable
    actual fun current(): OrientationType? {
        val window = LocalWindowInfo.current.containerSize
        if (window.width == 0 || window.height == 0) return null
        return OrientationIos.from(window.width.toFloat(), window.height.toFloat())
    }
}
