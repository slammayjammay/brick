package io.scottmckenzie.brick.orientation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import io.scottmckenzie.brick.config.OrientationType

actual object ScreenOrientation {
    @Composable
    actual fun current(): OrientationType? = OrientationAndroid.from(LocalConfiguration.current.orientation)
}
