package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.ui.unit.Dp
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.uimarkdown.MarkdownWidget

// Every widget tag the tutorial's markdown can use, by name. The demo
// keyboards run on the config [demoConfig] loads. Try out runs on the config
// [loadTryOutConfig] gives instead.
// [horizontalPadding] pads the left and right of everything but the keyboard
// in a widget that fills the width of the page.
internal class TutorialWidgets(
    demoConfig: DemoConfig,
    loadTryOutConfig: suspend () -> ConfigLoadResultType,
    clipboard: TextClipboard,
    horizontalPadding: Dp,
) {

    val byName: Map<String, MarkdownWidget> = mapOf(
        "Keyboard" to MarkdownWidget({ KeyboardWidgetTag.read(it) }) { KeyboardWidgetUI(it, demoConfig) },
        "KeyboardContainerVsBody" to MarkdownWidget({ requireNoAttributes(it) }) {
            KeyboardContainerVsBodyWidgetUI(demoConfig)
        },
        "Spacer" to MarkdownWidget({ SpacerWidgetTag.sizeDp(it) }) { SpacerWidgetUI(it) },
        "TypingWalkthrough" to MarkdownWidget({ requireNoAttributes(it) }) {
            TypingWalkthroughWidgetUI(demoConfig, horizontalPadding)
        },
        "TryOut" to MarkdownWidget({ requireNoAttributes(it) }) {
            TryOutWidgetUI(loadTryOutConfig, clipboard, horizontalPadding)
        },
    )

    companion object {
        // Throws when [tag] has any attribute or flag.
        fun requireNoAttributes(tag: MarkdownWidgetTagType) {
            require(tag.values.isEmpty() && tag.flags.isEmpty()) {
                "${tag.name} takes no attributes, got ${tag.values.keys + tag.flags}"
            }
        }
    }
}
