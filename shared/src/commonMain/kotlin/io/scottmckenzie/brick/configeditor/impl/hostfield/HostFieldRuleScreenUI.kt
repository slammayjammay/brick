package io.scottmckenzie.brick.configeditor.impl.hostfield

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configeditor.impl.command.CommandListUI
import io.scottmckenzie.brick.fieldtraits.FieldCapitalizationType
import io.scottmckenzie.brick.fieldtraits.FieldEnterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldLinesType
import io.scottmckenzie.brick.fieldtraits.FieldPlatformExtraType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uidropdown.MultiSelectDropdownFieldUI
import io.scottmckenzie.brick.uidropdown.SelectDropdownFieldUI
import io.scottmckenzie.brick.uilocalization.Localized

// Edits one on_host_field_detect rule, or a new one when [rule] is null. Apply
// hands the finished rule to the caller and Back discards the edits.
@Composable
internal fun HostFieldRuleScreenUI(
    rule: HostFieldRuleType?,
    onBack: () -> Unit,
    onApply: (HostFieldRuleType) -> Unit,
    onMessage: (DisplayText) -> Unit,
    modifier: Modifier = Modifier,
) {
    var form by remember { mutableStateOf(HostFieldRuleForm.of(rule)) }
    val filter = form.filter

    fun applyRule() {
        val newRule = try {
            form.toRule()
        } catch (e: Exception) {
            onMessage((e as? DisplayTextException)?.text ?: DisplayText.Resource(Strings.editor_invalid_input))
            return
        }
        onApply(newRule)
    }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            EditorHeaderUI(
                title = Localized.text(Strings.editor_rule_title),
                onBack = onBack,
                backTestTag = "hostFieldRuleEditorBack",
                onApply = ::applyRule,
                applyEnabled = form.canApply,
                applyTestTag = "hostFieldRuleEditorApply",
            )
            DescribedFieldUI(Localized.text(Strings.editor_rule_name_help)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form = form.copy(name = it) },
                    placeholder = { Text(Localized.text(Strings.editor_rule_name)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hostFieldRuleEditorName"),
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_kind_help)) {
                TraitDropdownUI(
                    label = Localized.text(Strings.editor_rule_kind),
                    value = filter.kind,
                    options = FieldKindType.entries,
                    configName = { it.configName },
                    onSelect = { form = form.copy(filter = filter.copy(kind = it)) },
                    testTag = "hostFieldRuleEditorKind",
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_enter_help)) {
                TraitDropdownUI(
                    label = Localized.text(Strings.editor_rule_enter),
                    value = filter.enter,
                    options = FieldEnterType.entries,
                    configName = { it.configName },
                    onSelect = { form = form.copy(filter = filter.copy(enter = it)) },
                    testTag = "hostFieldRuleEditorEnter",
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_capitalization_help)) {
                TraitDropdownUI(
                    label = Localized.text(Strings.editor_rule_capitalization),
                    value = filter.capitalization,
                    options = FieldCapitalizationType.entries,
                    configName = { it.configName },
                    onSelect = { form = form.copy(filter = filter.copy(capitalization = it)) },
                    testTag = "hostFieldRuleEditorCapitalization",
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_lines_help)) {
                TraitDropdownUI(
                    label = Localized.text(Strings.editor_rule_lines),
                    value = filter.lines,
                    options = FieldLinesType.entries,
                    configName = { it.configName },
                    onSelect = { form = form.copy(filter = filter.copy(lines = it)) },
                    testTag = "hostFieldRuleEditorLines",
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_visibility_help)) {
                TraitDropdownUI(
                    label = Localized.text(Strings.editor_rule_visibility),
                    value = filter.visibility,
                    options = FieldVisibilityType.entries,
                    configName = { it.configName },
                    onSelect = { form = form.copy(filter = filter.copy(visibility = it)) },
                    testTag = "hostFieldRuleEditorVisibility",
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_platform_extras_help)) {
                MultiSelectDropdownFieldUI(
                    label = Localized.text(Strings.editor_rule_platform_extras),
                    options = FieldPlatformExtraType.entries.map { it.configName },
                    selected = filter.platformExtras.mapTo(mutableSetOf()) { it.configName },
                    onSelectedChange = { picked ->
                        val extras = FieldPlatformExtraType.entries.filterTo(mutableSetOf()) { it.configName in picked }
                        form = form.copy(filter = filter.copy(platformExtras = extras))
                    },
                    noneLabel = Localized.text(Strings.editor_rule_any),
                    testTag = "hostFieldRuleEditorPlatformExtras",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            DescribedFieldUI(Localized.text(Strings.editor_rule_commands_help)) {
                CommandListUI(
                    commands = form.commands,
                    onCommandsChange = { form = form.copy(commands = it) },
                    testTagPrefix = "hostFieldRuleEditorCommand",
                )
            }
        }
    }
}

// A short description sitting close above [content], so the two read as one
// group.
@Composable
private fun DescribedFieldUI(
    description: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

// One trait's dropdown. [options] are shown by their config names, the same
// words the TOML uses; null is the "(any)" choice.
@Composable
private fun <T> TraitDropdownUI(
    label: String,
    value: T?,
    options: List<T>,
    configName: (T) -> String,
    onSelect: (T?) -> Unit,
    testTag: String,
) {
    SelectDropdownFieldUI(
        label = label,
        value = value?.let(configName),
        options = options.map(configName),
        onSelect = { picked -> onSelect(options.firstOrNull { configName(it) == picked }) },
        noneLabel = Localized.text(Strings.editor_rule_any),
        testTag = testTag,
        modifier = Modifier.fillMaxWidth(),
    )
}
