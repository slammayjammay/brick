package io.scottmckenzie.brick.tutorial.impl.page

import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.ContentFilesOnDisk
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.markdown.MarkdownDocument
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import io.scottmckenzie.brick.tutorial.TutorialSection
import io.scottmckenzie.brick.tutorial.impl.widget.DemoConfig
import io.scottmckenzie.brick.tutorial.impl.widget.TutorialWidgets
import kotlin.test.Test
import kotlin.test.assertEquals

class TutorialSectionTest {

    private val unused = ConfigLoadResultType.Failed(DisplayText.Plain("unused"))

    // Markdown that can't be read, including widget tags, is shown as written.
    // This catches that for the finished page text, including whatever the
    // build-time directives filled in, on every platform and in every language.
    @Test
    fun everySectionReadsWithoutProblems() {
        val widgets = TutorialWidgets(
            demoConfig = DemoConfig { unused },
            loadTryOutConfig = { unused },
            clipboard = InMemoryClipboard(),
            horizontalPadding = 0.dp,
        ).byName
        for (folder in ContentFilesOnDisk.folders) {
            for (section in TutorialSection.entries) {
                val markdown = ContentFilesOnDisk.read(folder, section.markdown) ?: continue
                assertEquals(emptyList(), MarkdownDocument.parse(markdown, widgets).problems, "$folder/${section.id}")
            }
        }
    }

    @Test
    fun idsAndLabelsAreUnique() {
        val sections = TutorialSection.entries
        assertEquals(sections.size, sections.map { it.id }.toSet().size)
        assertEquals(sections.size, sections.map { it.label }.toSet().size)
    }
}
