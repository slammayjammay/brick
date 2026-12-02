package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.scottmckenzie.brick.config.LayoutResolveResultType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.uilocalization.Localized

// A draft's [result] as a preview. While the draft does not resolve, the last
// layout it resolved to stays shown.
@Composable
internal fun rememberDraftPreview(result: LayoutResolveResultType): DraftPreviewType {
    val last = remember { LastResolved() }
    return when (result) {
        is LayoutResolveResultType.Resolved -> {
            last.layout = result.layout
            DraftPreviewType(result.layout, problem = null)
        }
        is LayoutResolveResultType.Failed -> DraftPreviewType(last.layout, ConfigToml.problemText(result.problem))
    }
}

private class LastResolved {
    var layout: LayoutType? = null
}

@Composable
internal fun DraftProblemUI(problem: DisplayText, modifier: Modifier = Modifier) {
    Text(
        text = Localized.text(problem),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier.testTag("draftProblem"),
    )
}
