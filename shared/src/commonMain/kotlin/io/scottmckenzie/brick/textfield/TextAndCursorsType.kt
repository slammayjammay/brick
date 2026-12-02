package io.scottmckenzie.brick.textfield

// One read of the focused field: its text, where that text starts in the
// document, and where the selection sits in that text. The anchor is where the
// selection began and the active end is the side that moves when it is
// extended, so anchor may be greater than active.
data class TextAndCursorsType(
    val text: String,
    // Null when the platform can't tell where [text] starts in the document.
    val startOffset: Int?,
    // Offsets into [text].
    val anchor: Int,
    val active: Int,
)
