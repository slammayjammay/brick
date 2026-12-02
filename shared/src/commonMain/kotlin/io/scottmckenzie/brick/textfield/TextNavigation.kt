package io.scottmckenzie.brick.textfield

import kotlin.math.abs

// Where a move lands in plain text: by line, by grapheme, by word, or to a
// character. Lines are split only by '\n', so a line the field wraps on screen
// counts as one. Offsets are UTF-16 offsets into the text.
internal object TextNavigation {

    fun lineStart(text: CharSequence, offset: Int): Int {
        var i = offset
        while (i > 0 && text[i - 1] != '\n') i--
        return i
    }

    fun lineEnd(text: CharSequence, offset: Int): Int {
        var i = offset
        while (i < text.length && text[i] != '\n') i++
        return i
    }

    // Moves [y] lines, then [x] graphemes. A vertical move keeps the column
    // where the target line is long enough, else lands on its end; moving past
    // the first or last line lands on the start or end of the text. Horizontal
    // moves cross line breaks and stop at the ends of the text.
    fun move(text: CharSequence, from: Int, x: Int, y: Int): Int {
        var offset = from.coerceIn(0, text.length)
        if (y != 0) {
            val column = offset - lineStart(text, offset)
            for (step in 0 until abs(y)) {
                val next = if (y < 0) lineAbove(text, offset, column) else lineBelow(text, offset, column)
                if (next == offset) break
                offset = next
            }
        }
        for (step in 0 until abs(x)) {
            val next = if (x < 0) Graphemes.previousBoundary(text, offset) else Graphemes.nextBoundary(text, offset)
            if (next == offset) break
            offset = next
        }
        return offset
    }

    // The start of the word before [cursor]: skips non-word characters, then
    // the word characters before them.
    fun previousWordStart(text: CharSequence, cursor: Int, isWordChar: (Char) -> Boolean): Int {
        var i = cursor
        while (i > 0 && !isWordChar(text[i - 1])) i--
        while (i > 0 && isWordChar(text[i - 1])) i--
        return i
    }

    // The end of the word after [cursor]: skips non-word characters, then the
    // word characters after them.
    fun nextWordEnd(text: CharSequence, cursor: Int, isWordChar: (Char) -> Boolean): Int {
        var i = cursor
        while (i < text.length && !isWordChar(text[i])) i++
        while (i < text.length && isWordChar(text[i])) i++
        return i
    }

    // The start of the first blank line above [offset]'s line, or 0 when there
    // is none. A blank line holds only whitespace. When the cursor is on a
    // blank line, that line and the blank lines above it are skipped first, so
    // repeating the move steps from one gap to the next.
    fun previousBlankLine(text: CharSequence, offset: Int): Int {
        var start = lineStart(text, offset)
        while (isBlankLine(text, start)) start = previousLineStart(text, start) ?: return 0
        while (true) {
            start = previousLineStart(text, start) ?: return 0
            if (isBlankLine(text, start)) return start
        }
    }

    // The start of the first blank line below [offset]'s line, or the end of
    // the text when there is none. Skips blank lines like [previousBlankLine],
    // going down.
    fun nextBlankLine(text: CharSequence, offset: Int): Int {
        var start = lineStart(text, offset)
        while (isBlankLine(text, start)) start = nextLineStart(text, start) ?: return text.length
        while (true) {
            start = nextLineStart(text, start) ?: return text.length
            if (isBlankLine(text, start)) return start
        }
    }

    // Local index of the nearest match to [target] from [fromOffset], or null.
    //
    // - Forward: the first index >= fromOffset whose char matches.
    // - Backward: the first index <= fromOffset - 2 whose char matches. The
    //   char at fromOffset - 1 is never a match candidate -- the cursor lands
    //   *after* a matched char, so matching it would leave the cursor where it
    //   started -- but it IS still walked for the newline stop below, so a
    //   sameLine search with the cursor against a line boundary no-ops instead
    //   of jumping lines. Forward has no such exclusion (every match lands
    //   somewhere new).
    // - When [crossNewlines] is false, the walk stops -- without matching -- at
    //   the first '\n' in the search direction, so a '\n' target can never be
    //   hit.
    // - [ignoreCase] compares one Char at a time (never as a string).
    // - [fromOffset] is coerced into 0..text.length.
    fun findChar(
        text: String,
        fromOffset: Int,
        target: Char,
        forward: Boolean,
        crossNewlines: Boolean,
        ignoreCase: Boolean,
    ): Int? {
        val origin = fromOffset.coerceIn(0, text.length)
        val wanted = if (ignoreCase) target.lowercaseChar() else target
        fun matches(c: Char) = (if (ignoreCase) c.lowercaseChar() else c) == wanted

        // Backward starts one behind the origin so the newline stop sees a
        // '\n' sitting right against the cursor; that first position is walked
        // but not matched (see above).
        val indices = if (forward) origin until text.length else (origin - 1) downTo 0
        for (i in indices) {
            val c = text[i]
            if (!crossNewlines && c == '\n') return null
            val matchable = forward || i <= origin - 2
            if (matchable && matches(c)) return i
        }
        return null
    }

    private fun isBlankLine(text: CharSequence, start: Int): Boolean {
        var i = start
        while (i < text.length && text[i] != '\n') {
            if (!text[i].isWhitespace()) return false
            i++
        }
        return true
    }

    private fun previousLineStart(text: CharSequence, start: Int): Int? =
        if (start == 0) null else lineStart(text, start - 1)

    private fun nextLineStart(text: CharSequence, start: Int): Int? {
        val end = lineEnd(text, start)
        return if (end == text.length) null else end + 1
    }

    // The same column on the previous line, or the start of the text when
    // there is none.
    private fun lineAbove(text: CharSequence, offset: Int, column: Int): Int {
        val currentStart = lineStart(text, offset)
        if (currentStart == 0) return 0
        val previousEnd = currentStart - 1
        val previousStart = lineStart(text, previousEnd)
        return minOf(previousStart + column, previousEnd)
    }

    // The same column on the next line, or the end of the text when there is
    // none.
    private fun lineBelow(text: CharSequence, offset: Int, column: Int): Int {
        val currentEnd = lineEnd(text, offset)
        if (currentEnd == text.length) return text.length
        val nextStart = currentEnd + 1
        return minOf(nextStart + column, lineEnd(text, nextStart))
    }
}
