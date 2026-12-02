package io.scottmckenzie.brick.color

import kotlin.math.abs
import kotlin.math.roundToInt

// Converts between [ColorType] and [ColorHsvaType].
object ColorHsva {
    private const val BYTE_MAX = 255f

    fun fromColor(color: ColorType): ColorHsvaType {
        val r = color.red / BYTE_MAX
        val g = color.green / BYTE_MAX
        val b = color.blue / BYTE_MAX
        val max = maxOf(r, g, b)
        val delta = max - minOf(r, g, b)
        val hue = when {
            delta == 0f -> 0f
            max == r -> {
                val frac = (g - b) / delta
                (if (frac < 0f) frac + 6f else frac) * 60f
            }
            max == g -> ((b - r) / delta + 2f) * 60f
            else -> ((r - g) / delta + 4f) * 60f
        }
        val saturation = if (max == 0f) 0f else delta / max
        return ColorHsvaType.of(hue, saturation, max, color.alpha / BYTE_MAX)
    }

    fun toColor(hsva: ColorHsvaType): ColorType {
        val chroma = hsva.value * hsva.saturation
        val x = chroma * (1f - abs((hsva.hue / 60f) % 2f - 1f))
        val m = hsva.value - chroma
        val (r, g, b) = when {
            hsva.hue < 60f -> Triple(chroma, x, 0f)
            hsva.hue < 120f -> Triple(x, chroma, 0f)
            hsva.hue < 180f -> Triple(0f, chroma, x)
            hsva.hue < 240f -> Triple(0f, x, chroma)
            hsva.hue < 300f -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        return ColorType(
            (byteOf(r + m) shl 24) or
                (byteOf(g + m) shl 16) or
                (byteOf(b + m) shl 8) or
                byteOf(hsva.alpha),
        )
    }

    private fun byteOf(fraction: Float): UInt =
        (fraction * BYTE_MAX).roundToInt().coerceIn(0, 255).toUInt()
}
