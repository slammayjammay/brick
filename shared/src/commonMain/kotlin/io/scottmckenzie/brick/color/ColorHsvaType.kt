package io.scottmckenzie.brick.color

// A color as hue, saturation, value and alpha. Hue is in degrees, 0 up to but
// not including 360; the others run from 0 to 1. Kept apart from [ColorType]
// because many of these map to one rgba, e.g. any hue at saturation 0, so a
// picker can hold on to a hue while the color passes through gray.
@ConsistentCopyVisibility
data class ColorHsvaType private constructor(
    val hue: Float,
    val saturation: Float,
    val value: Float,
    val alpha: Float,
) {
    fun withHue(hue: Float): ColorHsvaType = of(hue, saturation, value, alpha)

    fun withSaturationValue(saturation: Float, value: Float): ColorHsvaType =
        of(hue, saturation, value, alpha)

    fun withAlpha(alpha: Float): ColorHsvaType = of(hue, saturation, value, alpha)

    companion object {
        // Wraps [hue] into range and clamps the rest.
        fun of(hue: Float, saturation: Float, value: Float, alpha: Float): ColorHsvaType =
            ColorHsvaType(
                hue = ((hue % 360f) + 360f) % 360f,
                saturation = saturation.coerceIn(0f, 1f),
                value = value.coerceIn(0f, 1f),
                alpha = alpha.coerceIn(0f, 1f),
            )
    }
}
