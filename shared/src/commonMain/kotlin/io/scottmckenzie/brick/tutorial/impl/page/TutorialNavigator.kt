package io.scottmckenzie.brick.tutorial.impl.page

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.tutorial.TutorialSection

// Which section is shown, and the heading a link asked for. A jump is
// possible once a heading is wanted and the shown page has reported where its
// headings are.
internal class TutorialNavigator(start: TutorialSection) {
    var section by mutableStateOf(start)
        private set
    private var wantedAnchor by mutableStateOf<String?>(null)
    private var offsets by mutableStateOf<Map<String, Int>>(emptyMap())

    // Scroll position of the wanted heading, or null if it is not wanted or
    // not known yet.
    val jumpTarget: Int? get() = wantedAnchor?.let { offsets[it] }

    // Shows [section] and wants its heading [anchor], if any. Moving to
    // another section forgets the headings the old page reported.
    fun show(section: TutorialSection, anchor: String? = null) {
        if (section != this.section) {
            this.section = section
            offsets = emptyMap()
        }
        wantedAnchor = anchor
    }

    // Follows a link from the markdown: "section", "section#heading", or
    // "#heading" for a heading of the shown section. A link to no section does
    // nothing.
    fun open(link: String) {
        val sectionId = link.substringBefore('#')
        val target = if (sectionId.isEmpty()) section else TutorialSection.fromId(sectionId)
        target?.let { show(it, link.substringAfter('#', "").ifEmpty { null }) }
    }

    fun reportHeadingOffsets(headingOffsets: Map<String, Int>) {
        offsets = headingOffsets
    }

    fun finishJump() {
        wantedAnchor = null
    }
}
