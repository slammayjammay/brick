package io.scottmckenzie.brick.color

// [rgba] holds red, green, blue and alpha, one byte each, red highest.
data class ColorType(val rgba: UInt) {
    val red: Int get() = (rgba shr 24 and 0xFFu).toInt()
    val green: Int get() = (rgba shr 16 and 0xFFu).toInt()
    val blue: Int get() = (rgba shr 8 and 0xFFu).toInt()
    val alpha: Int get() = (rgba and 0xFFu).toInt()
}
