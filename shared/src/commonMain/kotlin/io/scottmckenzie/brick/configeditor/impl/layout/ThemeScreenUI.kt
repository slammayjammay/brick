package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.ColorHex
import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.LayoutResolveResultType
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutThemeType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configeditor.impl.OrientationLabel
import io.scottmckenzie.brick.brickcore.NotifierType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uicolorpicker.ColorPickerUI
import io.scottmckenzie.brick.uilocalization.Localized

// Share of the space given to the color picker; the preview gets the rest.
private const val PICKER_SECTION_HEIGHT_RATIO = 0.5f

// Below these heights the screen scrolls instead of shrinking them further.
private val MIN_PICKER_HEIGHT = 300.dp
private val MIN_PREVIEW_HEIGHT = 200.dp

private val SECTION_GAP = 8.dp
private val SIDE_PADDING = 20.dp
private val VERTICAL_PADDING = 16.dp

// What the preview shows so the selected color can be seen.
private enum class PreviewDemo { None, Notifier, Buffer }

private data class ThemeColorField(
    val label: String,
    val get: (LayoutThemeType) -> ColorType,
    val getPartial: (PartialLayoutThemeType) -> ColorType?,
    val set: (PartialLayoutThemeType, ColorType?) -> PartialLayoutThemeType,
    val demo: PreviewDemo = PreviewDemo.None,
)

private val THEME_COLOR_FIELDS = listOf(
    ThemeColorField(Strings.editor_theme_container_bg, { it.containerBg }, { it.containerBg }, { t, v -> t.copy(containerBg = v) }),
    ThemeColorField(Strings.editor_theme_keyboard_border, { it.keyboardBorder }, { it.keyboardBorder }, { t, v -> t.copy(keyboardBorder = v) }),
    ThemeColorField(Strings.editor_theme_key_bg, { it.keyBg }, { it.keyBg }, { t, v -> t.copy(keyBg = v) }),
    ThemeColorField(Strings.editor_theme_key_fg, { it.keyFg }, { it.keyFg }, { t, v -> t.copy(keyFg = v) }),
    ThemeColorField(Strings.editor_theme_key_pressed_bg, { it.keyPressedBg }, { it.keyPressedBg }, { t, v -> t.copy(keyPressedBg = v) }),
    ThemeColorField(Strings.editor_theme_key_pressed_fg, { it.keyPressedFg }, { it.keyPressedFg }, { t, v -> t.copy(keyPressedFg = v) }),
    ThemeColorField(Strings.editor_theme_overlay_bg, { it.overlayBg }, { it.overlayBg }, { t, v -> t.copy(overlayBg = v) }),
    ThemeColorField(Strings.editor_theme_overlay_fg, { it.overlayFg }, { it.overlayFg }, { t, v -> t.copy(overlayFg = v) }),
    ThemeColorField(Strings.editor_theme_notifier_bg, { it.notifierBg }, { it.notifierBg }, { t, v -> t.copy(notifierBg = v) }, PreviewDemo.Notifier),
    ThemeColorField(Strings.editor_theme_notifier_fg, { it.notifierFg }, { it.notifierFg }, { t, v -> t.copy(notifierFg = v) }, PreviewDemo.Notifier),
    ThemeColorField(Strings.editor_theme_buffer_cursor, { it.bufferCursor }, { it.bufferCursor }, { t, v -> t.copy(bufferCursor = v) }, PreviewDemo.Buffer),
    ThemeColorField(Strings.editor_theme_buffer_goalpost, { it.bufferGoalpost }, { it.bufferGoalpost }, { t, v -> t.copy(bufferGoalpost = v) }, PreviewDemo.Buffer),
    ThemeColorField(Strings.editor_theme_buffer_goalpost_ends, { it.bufferGoalpostEnds }, { it.bufferGoalpostEnds }, { t, v -> t.copy(bufferGoalpostEnds = v) }, PreviewDemo.Buffer),
    ThemeColorField(Strings.editor_theme_buffer_highlight, { it.bufferHighlight }, { it.bufferHighlight }, { t, v -> t.copy(bufferHighlight = v) }, PreviewDemo.Buffer),
    ThemeColorField(Strings.editor_theme_buffer_unfocused_scrim, { it.bufferUnfocusedScrim }, { it.bufferUnfocusedScrim }, { t, v -> t.copy(bufferUnfocusedScrim = v) }, PreviewDemo.Buffer),
)

// Edits the global theme or one layout's theme, one color at a time. Only the
// colors the user picks are written.
@Composable
internal fun ThemeScreenUI(
    target: EditTargetType,
    draft: PartialConfigType,
    onApply: (PartialLayoutThemeType) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val theme = (target.configIn(draft) ?: return).theme
    val header = when (target) {
        is EditTargetType.Global -> Localized.text(Strings.editor_theme_global_title)
        is EditTargetType.Layout -> Localized.text(Strings.editor_theme_layout_title, target.name)
    } + OrientationLabel.suffix(target.orientation)
    var draftTheme by remember(theme) { mutableStateOf(theme ?: PartialLayoutThemeType()) }
    var selectedIndex by remember { mutableStateOf(0) }
    // Bumped on unset so the picker restarts showing the fallback color.
    var unsetCount by remember { mutableIntStateOf(0) }
    val field = THEME_COLOR_FIELDS[selectedIndex]
    val wantsBuffer = field.demo == PreviewDemo.Buffer
    val draftPreview = rememberDraftPreview(
        remember(target, draft, draftTheme, wantsBuffer) {
            previewOf(target, draft, draftTheme, wantsBuffer)
        } ?: return,
    )

    var controlsHeightPx by remember { mutableIntStateOf(0) }

    Surface(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val controlsHeight = with(LocalDensity.current) { controlsHeightPx.toDp() }
            val sectionsHeight = maxHeight - VERTICAL_PADDING * 2 - controlsHeight - SECTION_GAP * 2
            // Padding goes inside the scroll so the margins can be dragged to scroll.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SIDE_PADDING, vertical = VERTICAL_PADDING),
                verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val previewLayout = draftPreview.layout
                Column(
                    modifier = Modifier.onSizeChanged { controlsHeightPx = it.height },
                    verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
                ) {
                    EditorHeaderUI(
                        title = header,
                        onBack = onBack,
                        backTestTag = "themeEditorBack",
                        onApply = { onApply(draftTheme) },
                        applyTestTag = "themeEditorApply",
                    )
                    draftPreview.problem?.let { DraftProblemUI(it) }
                    if (previewLayout != null) {
                        ThemeColorFieldDropdown(
                            selected = field,
                            onSelect = { selectedIndex = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SelectedColorRow(
                            color = field.getPartial(draftTheme),
                            onUnset = {
                                draftTheme = field.set(draftTheme, null)
                                unsetCount++
                            },
                        )
                    }
                }
                if (previewLayout == null) return@Column
                val shownTheme = previewLayout.config.theme
                val notification = when (field.demo) {
                    PreviewDemo.None -> null
                    PreviewDemo.Notifier -> NotifierType(0, DisplayText.Resource(Strings.editor_theme_demo_notification))
                    PreviewDemo.Buffer -> if (previewLayout.buffer == null) {
                        NotifierType(0, noBufferWarning(target))
                    } else {
                        null
                    }
                }

                key(field.label, unsetCount) {
                    ColorPickerUI(
                        initialColor = field.get(shownTheme),
                        onColorSelected = { color -> draftTheme = field.set(draftTheme, color) },
                        onColorChange = { color -> draftTheme = field.set(draftTheme, color) },
                        expandColorBox = true,
                        showTextInputs = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((sectionsHeight * PICKER_SECTION_HEIGHT_RATIO).coerceAtLeast(MIN_PICKER_HEIGHT)),
                    )
                }

                // Inset inside a box painted with the container color, since the
                // preview draws only the keyboard body, not the container around it.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((sectionsHeight * (1f - PICKER_SECTION_HEIGHT_RATIO)).coerceAtLeast(MIN_PREVIEW_HEIGHT))
                        .background(shownTheme.containerBg.toCompose()),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.fillMaxSize(0.9f), contentAlignment = Alignment.Center) {
                        LayoutPreviewUI(
                            layout = previewLayout,
                            orientation = target.orientation,
                            notification = notification,
                            modifier = Modifier.testTag("themeEditorPreview"),
                        )
                    }
                }
            }
        }
    }
}

private fun noBufferWarning(target: EditTargetType): DisplayText = when (target) {
    is EditTargetType.Global -> DisplayText.Resource(Strings.editor_theme_no_buffer_global)
    is EditTargetType.Layout -> DisplayText.Resource(Strings.editor_theme_no_buffer_layout)
}

// The layout the preview shows with [theme] as the theme being edited, or null
// when [draft] has no such layout.
private fun previewOf(
    target: EditTargetType,
    draft: PartialConfigType,
    theme: PartialLayoutThemeType,
    wantsBuffer: Boolean,
): LayoutResolveResultType? {
    val config = target.configIn(draft) ?: return null
    val candidate = target.replacedIn(draft, config.copy(theme = theme))
    return when (target) {
        is EditTargetType.Global -> GlobalOnlyLayout.themePreview(candidate, target.orientation, wantsBuffer)
        is EditTargetType.Layout -> candidate.layoutsByName[target.name]?.let { layout ->
            ConfigResolver.resolveLayout(
                layout,
                candidate.globalLayoutsConfig,
                candidate.globalLayoutsConfigWhen,
                target.orientation,
            )
        }
    }
}

@Composable
private fun SelectedColorRow(
    color: ColorType?,
    onUnset: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = Localized.text(
                Strings.editor_theme_selected,
                color?.let { ColorHex.format(it) } ?: Localized.text(Strings.editor_theme_unset_value),
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .testTag("themeEditorSelected"),
        )
        OutlinedButton(
            onClick = onUnset,
            enabled = color != null,
            modifier = Modifier.testTag("themeEditorUnset"),
        ) {
            Text(Localized.text(Strings.editor_theme_unset))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeColorFieldDropdown(
    selected: ThemeColorField,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("themeEditorFieldDropdown"),
        ) {
            Text(
                text = Localized.text(selected.label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            THEME_COLOR_FIELDS.forEachIndexed { index, colorField ->
                DropdownMenuItem(
                    text = { Text(Localized.text(colorField.label)) },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    },
                    modifier = Modifier.testTag("themeEditorFieldOption-${colorField.label}"),
                )
            }
        }
    }
}
