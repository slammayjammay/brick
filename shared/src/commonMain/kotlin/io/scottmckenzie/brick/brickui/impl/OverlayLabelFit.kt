package io.scottmckenzie.brick.brickui.impl

private const val MAX_LINE_CHARS = 6

// Shorter lines are sized as if this many characters wide, leaving room for
// symbols wider than CHAR_WIDTH_PER_FONT.
private const val MIN_LINE_CHARS = 3

private const val CHAR_WIDTH_PER_FONT = 0.6f

// Splits an overlay label evenly into lines of at most MAX_LINE_CHARS and
// sizes its font at a base size, smaller only when needed to fit a cell.
internal class OverlayLabelFit(label: String) {
    private val lines: List<List<String>> = splitEvenly(characters(label))

    val text: String = lines.joinToString("\n") { it.joinToString("") }

    fun fontDp(baseFontDp: Float, cellWidthDp: Float, cellHeightDp: Float): Float = minOf(
        baseFontDp,
        cellWidthDp / (maxOf(lines.maxOf { it.size }, MIN_LINE_CHARS) * CHAR_WIDTH_PER_FONT),
        cellHeightDp / (lines.size * LINE_HEIGHT_PER_FONT),
    )

    // One entry per code point, so a surrogate pair is never split.
    private fun characters(label: String): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        while (start < label.length) {
            val end = if (label[start].isHighSurrogate() && start + 1 < label.length) start + 2 else start + 1
            result += label.substring(start, end)
            start = end
        }
        return result
    }

    // Earlier lines take the extra characters when they don't divide evenly.
    private fun splitEvenly(chars: List<String>): List<List<String>> {
        val lineCount = maxOf(1, (chars.size + MAX_LINE_CHARS - 1) / MAX_LINE_CHARS)
        val base = chars.size / lineCount
        val extra = chars.size % lineCount
        var start = 0
        return List(lineCount) { index ->
            val end = start + base + if (index < extra) 1 else 0
            chars.subList(start, end).also { start = end }
        }
    }

    companion object {
        const val LINE_HEIGHT_PER_FONT = 1.2f
    }
}
