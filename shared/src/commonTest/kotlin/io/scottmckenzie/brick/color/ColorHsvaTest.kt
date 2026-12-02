package io.scottmckenzie.brick.color

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorHsvaTest {

    @Test fun `pure red reads as hue 0 and full saturation and value`() {
        val hsva = ColorHsva.fromColor(ColorType(0xff0000ffu))
        assertEquals(0f, hsva.hue, 0.001f)
        assertEquals(1f, hsva.saturation, 0.001f)
        assertEquals(1f, hsva.value, 0.001f)
        assertEquals(1f, hsva.alpha, 0.001f)
    }

    @Test fun `primaries convert back exactly`() {
        assertEquals(ColorType(0xff0000ffu), ColorHsva.toColor(ColorHsvaType.of(0f, 1f, 1f, 1f)))
        assertEquals(ColorType(0x00ff00ffu), ColorHsva.toColor(ColorHsvaType.of(120f, 1f, 1f, 1f)))
        assertEquals(ColorType(0x0000ffffu), ColorHsva.toColor(ColorHsvaType.of(240f, 1f, 1f, 1f)))
    }

    @Test fun `colors round-trip exactly`() {
        val colors = listOf(
            0x822fa8ffu, 0x123456ccu, 0x000000ffu, 0xffffff00u, 0x7f7f7f80u, 0xfe0001ffu, 0x0e141cffu,
        )
        for (rgba in colors) {
            val color = ColorType(rgba)
            assertEquals(color, ColorHsva.toColor(ColorHsva.fromColor(color)), "0x${rgba.toString(16)}")
        }
    }

    @Test fun `gray has zero saturation and any hue converts to the same gray`() {
        val gray = ColorType(0x808080ffu)
        val hsva = ColorHsva.fromColor(gray)
        assertEquals(0f, hsva.saturation, 0.001f)
        assertEquals(gray, ColorHsva.toColor(hsva.withHue(200f)))
    }

    @Test fun `alpha is carried both ways`() {
        val color = ColorType(0x11223380u)
        assertEquals(0x80 / 255f, ColorHsva.fromColor(color).alpha, 0.001f)
        assertEquals(0x80, ColorHsva.toColor(ColorHsva.fromColor(color)).alpha)
    }

    @Test fun `hue wraps into range`() {
        assertEquals(0f, ColorHsvaType.of(360f, 1f, 1f, 1f).hue, 0.001f)
        assertEquals(330f, ColorHsvaType.of(-30f, 1f, 1f, 1f).hue, 0.001f)
        assertEquals(10f, ColorHsvaType.of(730f, 1f, 1f, 1f).hue, 0.001f)
    }

    @Test fun `saturation value and alpha clamp into range`() {
        val hsva = ColorHsvaType.of(0f, -1f, 2f, 5f)
        assertEquals(0f, hsva.saturation)
        assertEquals(1f, hsva.value)
        assertEquals(1f, hsva.alpha)
    }

    @Test fun `with functions keep the other parts and normalize`() {
        val hsva = ColorHsvaType.of(100f, 0.5f, 0.5f, 0.5f)
        assertEquals(ColorHsvaType.of(10f, 0.5f, 0.5f, 0.5f), hsva.withHue(370f))
        assertEquals(ColorHsvaType.of(100f, 1f, 0f, 0.5f), hsva.withSaturationValue(3f, -3f))
        assertEquals(ColorHsvaType.of(100f, 0.5f, 0.5f, 1f), hsva.withAlpha(2f))
    }
}
