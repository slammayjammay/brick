package io.scottmckenzie.brick.orientation

import androidx.compose.runtime.Composable
import io.scottmckenzie.brick.config.OrientationType

expect object ScreenOrientation {
    // Which way the window this is drawn in faces, kept current as it
    // changes. Null when the platform can't tell.
    @Composable
    fun current(): OrientationType?
}
