package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.localization.ContentFilesOnDisk
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.markdown.MarkdownDocument
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import io.scottmckenzie.brick.tutorial.TutorialSection
import io.scottmckenzie.brick.tutorial.impl.typing.TypingPlanner
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

// A Keyboard that types crashes its page when its text can't be typed after
// its commands run. This catches that for the finished page text on every
// platform and in every language, on the shipped config.
class TutorialWidgetsTest {

    private val config: ConfigType by lazy {
        parseAndResolveOrThrow(SystemFileSystem.source(Path("src/commonMain/composeResources/files/config.toml")).buffered().readString())
    }

    private val unused = ConfigLoadResultType.Failed(DisplayText.Plain("unused"))

    @Test
    fun everyTypingKeyboardInEveryPageCanType() {
        val widgets = TutorialWidgets(
            demoConfig = DemoConfig { unused },
            loadTryOutConfig = { unused },
            clipboard = InMemoryClipboard(),
            horizontalPadding = 0.dp,
        ).byName
        var typingCount = 0
        for (folder in ContentFilesOnDisk.folders) {
            for (section in TutorialSection.entries) {
                val markdown = ContentFilesOnDisk.read(folder, section.markdown) ?: continue
                for (tag in MarkdownDocument.parse(markdown, widgets).widgets.filter { it.name == "Keyboard" }) {
                    val keyboard = KeyboardWidgetTag.read(tag)
                    val typing = keyboard.typing ?: continue
                    TypingPlanner(config).plan(keyboard.init, typing)
                    typingCount++
                }
            }
        }
        assertTrue(typingCount > 0, "no typing Keyboard found in any page")
    }
}
