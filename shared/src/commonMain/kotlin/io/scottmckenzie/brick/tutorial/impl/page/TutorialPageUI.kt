package io.scottmckenzie.brick.tutorial.impl.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.tutorial.impl.widget.DemoConfig
import io.scottmckenzie.brick.tutorial.impl.widget.TutorialWidgets
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uimarkdown.MarkdownUI

// The page of the section [navigator] shows, scrolled to the heading it
// jumps to. [padding] pads the page's content; [sidePadding] is the extra
// space on each side beyond it.
@Composable
internal fun TutorialPageUI(
    navigator: TutorialNavigator,
    demoConfig: DemoConfig,
    loadTryOutConfig: suspend () -> ConfigLoadResultType,
    clipboard: TextClipboard,
    padding: Dp,
    sidePadding: Dp,
    modifier: Modifier = Modifier,
) {
    val section = navigator.section
    val widgets = remember(demoConfig, loadTryOutConfig, clipboard, padding) {
        TutorialWidgets(demoConfig, loadTryOutConfig, clipboard, padding)
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(section) { scrollState.scrollTo(0) }
    val jumpTarget = navigator.jumpTarget
    LaunchedEffect(jumpTarget) {
        if (jumpTarget != null) {
            try {
                scrollState.animateScrollTo(jumpTarget)
            } finally {
                navigator.finishJump()
            }
        }
    }
    // The controls above already pad the top. The markdown starts at the top
    // of the scrolled content, so its heading offsets are scroll positions.
    val pageModifier = if (section.scrolls) {
        modifier
            .verticalScroll(scrollState)
            .padding(start = sidePadding + padding, end = sidePadding + padding, bottom = padding)
    } else {
        modifier.padding(horizontal = sidePadding).fillMaxSize()
    }
    val uriHandler = LocalUriHandler.current
    MarkdownUI(
        markdown = Localized.text(section.markdown),
        modifier = pageModifier,
        widgets = widgets.byName,
        onLink = { link ->
            if (link.startsWith("https://")) uriHandler.openUri(link) else navigator.open(link)
        },
        onHeadingOffsets = navigator::reportHeadingOffsets,
    )
}
