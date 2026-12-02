package io.scottmckenzie.brick.orientation

import android.content.res.Configuration
import io.scottmckenzie.brick.config.OrientationType

object OrientationAndroid {
    // [orientation] is Android's Configuration.orientation. Null when it is
    // neither portrait nor landscape.
    fun from(orientation: Int): OrientationType? = when (orientation) {
        Configuration.ORIENTATION_PORTRAIT -> OrientationType.PORTRAIT
        Configuration.ORIENTATION_LANDSCAPE -> OrientationType.LANDSCAPE
        else -> null
    }
}
