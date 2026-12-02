package io.scottmckenzie.brick.color

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColorHexTest {

    @Test fun `formats as hash then red green blue alpha`() {
        assertEquals("#822fa8ff", ColorHex.format(ColorType(0x822fa8ffu)))
    }

    @Test fun `formatting pads small values`() {
        assertEquals("#000000ff", ColorHex.format(ColorType(0x000000ffu)))
        assertEquals("#00000000", ColorHex.format(ColorType(0u)))
    }

    @Test fun `parse reads what format wrote`() {
        val color = ColorType(0x822fa8ffu)
        assertEquals(color, ColorHex.parse(ColorHex.format(color)))
    }

    @Test fun `parse accepts either letter case`() {
        assertEquals(ColorType(0x822fa8ffu), ColorHex.parse("#822FA8FF"))
    }

    @Test fun `parse rejects a missing hash`() {
        assertNull(ColorHex.parse("822fa8ff"))
    }

    @Test fun `parse rejects the wrong length`() {
        assertNull(ColorHex.parse("#822fa8"))
        assertNull(ColorHex.parse("#822fa8ff00"))
    }

    @Test fun `parse rejects non-hex characters`() {
        assertNull(ColorHex.parse("#zz2fa8ff"))
    }
}
