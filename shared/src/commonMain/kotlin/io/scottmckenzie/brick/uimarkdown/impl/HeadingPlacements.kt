package io.scottmckenzie.brick.uimarkdown.impl

import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.roundToInt

// Tracks where each heading is drawn and reports its distance from the top of
// the column whenever any of them change.
internal class HeadingPlacements(private val onOffsets: (Map<String, Int>) -> Unit) {
    private var column: LayoutCoordinates? = null

    // TODO: two headings in one document with the same text share an anchor,
    // so only one of them is kept here.
    private val headings = mutableMapOf<String, LayoutCoordinates>()
    private var reported: Map<String, Int>? = null

    fun columnPlaced(coordinates: LayoutCoordinates) {
        column = coordinates
        report()
    }

    fun headingPlaced(anchor: String, coordinates: LayoutCoordinates) {
        headings[anchor] = coordinates
        report()
    }

    private fun report() {
        val column = column ?: return
        val offsets = headings
            .filterValues { it.isAttached }
            .mapValues { column.localPositionOf(it.value).y.roundToInt() }
        if (offsets == reported) return
        reported = offsets
        onOffsets(offsets)
    }
}
