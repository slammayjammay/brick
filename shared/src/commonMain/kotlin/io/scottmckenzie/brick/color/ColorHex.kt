package io.scottmckenzie.brick.color

// A color as text: "#" then red, green, blue and alpha as two hex digits each.
object ColorHex {
    fun format(color: ColorType): String = "#" + color.rgba.toString(16).padStart(8, '0')

    // Null when [text] is not in that form. Either letter case is accepted.
    fun parse(text: String): ColorType? {
        if (text.length != 9 || text[0] != '#') return null
        val digits = text.substring(1)
        if (!digits.all { it in "0123456789abcdefABCDEF" }) return null
        return ColorType(digits.toUInt(16))
    }
}
