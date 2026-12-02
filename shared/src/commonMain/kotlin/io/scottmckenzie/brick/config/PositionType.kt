package io.scottmckenzie.brick.config

// A box inside the keyboard. Each edge is a fraction of the keyboard's width
// (left, right) or height (top, bottom), measured from its top-left corner.
data class PositionType(val left: Float, val top: Float, val right: Float, val bottom: Float)
