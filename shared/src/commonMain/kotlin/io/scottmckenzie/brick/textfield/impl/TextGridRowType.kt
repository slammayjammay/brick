package io.scottmckenzie.brick.textfield.impl

// One line of text, one grapheme per column. Offsets are UTF-16 offsets into
// the whole text.
internal data class TextGridRowType(
    // Where the line starts.
    val start: Int,
    // Where each grapheme starts. Its size is the row's width in columns.
    val cellStarts: List<Int>,
    // Just past the last grapheme, before any line break.
    val end: Int,
)
