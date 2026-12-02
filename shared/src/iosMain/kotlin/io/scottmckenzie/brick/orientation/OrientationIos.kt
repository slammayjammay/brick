package io.scottmckenzie.brick.orientation

import io.scottmckenzie.brick.config.OrientationType

object OrientationIos {
    // [width] and [height] are the screen's or window's, in the same unit.
    fun from(width: Float, height: Float): OrientationType =
        if (width > height) OrientationType.LANDSCAPE else OrientationType.PORTRAIT
}
