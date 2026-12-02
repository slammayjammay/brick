package io.scottmckenzie.brick.markdown

// Checks a widget tag before anything is drawn.
internal fun interface MarkdownWidgetReader {
    // Throws IllegalArgumentException when [tag] can't be drawn.
    fun read(tag: MarkdownWidgetTagType)
}
