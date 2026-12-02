package io.scottmckenzie.brick.configeditor.impl.hostfield

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uireorderlist.ReorderableListUI

// The on_host_field_detect rules in file order. Rules are identified to the
// caller by their position in [rules]. Nothing is edited here: Add and Edit
// open the rule editor, Delete asks first and then reports the position, and
// Reorder reports all the rules in their new order.
@Composable
internal fun HostFieldRuleListScreenUI(
    rules: List<HostFieldRuleType>,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onReorder: (List<HostFieldRuleType>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        EditorHeaderUI(
            title = Localized.text(Strings.editor_host_field_detect),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Text(
            text = Localized.text(Strings.editor_rules_help),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        )
        OutlinedButton(
            onClick = onAdd,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .testTag("hostFieldRulesAdd"),
        ) {
            Text(Localized.text(Strings.editor_rules_add))
        }
        ReorderableListUI(
            items = rules.withIndex().toList(),
            itemKey = { it.value.name },
            onReorder = { reordered -> onReorder(reordered.map { it.value }) },
            reorderItemContent = { (_, rule) ->
                Text(text = rule.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        ) { (index, rule) ->
            HostFieldRuleListItem(
                name = rule.name,
                onEdit = { onEdit(index) },
                onDelete = { onDelete(index) },
            )
        }
    }
}

@Composable
private fun HostFieldRuleListItem(
    name: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hostFieldRule-$name"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.testTag("hostFieldRuleDelete-$name"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = Localized.text(Strings.button_delete))
            }
            VerticalDivider()
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("hostFieldRuleEdit-$name"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = Localized.text(Strings.button_edit))
            }
            VerticalDivider()
            Text(
                text = name,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .horizontalScroll(rememberScrollState()),
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(Localized.text(Strings.editor_rules_delete_title)) },
            text = { Text(Localized.text(Strings.editor_rules_delete_text, name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    },
                    modifier = Modifier.testTag("hostFieldRuleDeleteConfirm-$name"),
                ) {
                    Text(Localized.text(Strings.button_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(Localized.text(Strings.button_cancel))
                }
            },
        )
    }
}
