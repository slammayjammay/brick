package io.scottmckenzie.brick.textfield


// Where one user-perceived character ends and the next begins, for places with
// no platform text API to ask. Deliberately simple: it covers the common cases
// and nothing more.
//
// Handled: CR LF, surrogate pairs, combining marks, variation selectors, emoji
// skin tones, zero width joiner sequences and regional indicator flag pairs.
//
// Everything else is split one code point at a time, so rarer scripts and
// emoji can be cut in the wrong place. A zero width joiner joins whatever
// follows it.
//
// Indexes are UTF-16 offsets. A lone surrogate is its own cluster.
internal object Graphemes {
    private const val CR = 0x0D
    private const val LF = 0x0A
    private const val ZERO_WIDTH_NON_JOINER = 0x200C
    private const val ZERO_WIDTH_JOINER = 0x200D
    private const val SUPPLEMENTARY_PLANE_START = 0x10000

    // The nearest boundary strictly before [index], or 0 when there is none.
    fun previousBoundary(text: CharSequence, index: Int): Int {
        var i = index.coerceIn(0, text.length)
        if (i == 0) return 0
        i--
        while (i > 0 && !isBoundary(text, i)) i--
        return i
    }

    // The nearest boundary strictly after [index], or the text length when
    // there is none.
    fun nextBoundary(text: CharSequence, index: Int): Int {
        var i = index.coerceIn(0, text.length)
        if (i == text.length) return i
        i++
        while (i < text.length && !isBoundary(text, i)) i++
        return i
    }

    // Whether a cluster boundary sits between the units at [pos] - 1 and
    // [pos]. Needs 0 < [pos] < the text length.
    private fun isBoundary(text: CharSequence, pos: Int): Boolean {
        if (text[pos - 1].isHighSurrogate() && text[pos].isLowSurrogate()) return false
        val previous = codePointBefore(text, pos)
        val next = codePointAt(text, pos)
        if (previous == CR && next == LF) return false
        if (previous == ZERO_WIDTH_JOINER || isExtending(next)) return false
        if (isRegionalIndicator(previous) && isRegionalIndicator(next)) {
            // Flags pair up from the start of the run, so a boundary follows
            // only a completed pair.
            return regionalIndicatorsBefore(text, pos) % 2 == 0
        }
        return true
    }

    private fun codePointAt(text: CharSequence, index: Int): Int {
        val unit = text[index]
        if (unit.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate()) {
            return toCodePoint(unit, text[index + 1])
        }
        return unit.code
    }

    private fun codePointBefore(text: CharSequence, index: Int): Int {
        val unit = text[index - 1]
        if (unit.isLowSurrogate() && index >= 2 && text[index - 2].isHighSurrogate()) {
            return toCodePoint(text[index - 2], unit)
        }
        return unit.code
    }

    private fun toCodePoint(high: Char, low: Char): Int =
        SUPPLEMENTARY_PLANE_START + ((high.code - 0xD800) shl 10) + (low.code - 0xDC00)

    private fun regionalIndicatorsBefore(text: CharSequence, pos: Int): Int {
        var count = 0
        var i = pos
        while (i > 0) {
            val cp = codePointBefore(text, i)
            if (!isRegionalIndicator(cp)) break
            count++
            i -= 2
        }
        return count
    }

    // Joins onto the character before it.
    private fun isExtending(cp: Int): Boolean {
        if (cp >= SUPPLEMENTARY_PLANE_START) return cp in 0x1F3FB..0x1F3FF // skin tones
        if (cp == ZERO_WIDTH_NON_JOINER || cp == ZERO_WIDTH_JOINER) return true
        if (cp in 0xFE00..0xFE0F) return true // variation selectors
        return when (cp.toChar().category) {
            CharCategory.NON_SPACING_MARK,
            CharCategory.ENCLOSING_MARK,
            CharCategory.COMBINING_SPACING_MARK,
            -> true
            else -> false
        }
    }

    private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF
}
