package io.scottmckenzie.brick.companion.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// A dialog listing items the user can make active, at most one at a time,
// below a first row for the default that's active when none of them are.
// [activeId] is null when the default is active. Each item can be deleted
// once the user confirms. [testTag] prefixes the tags of the rows and buttons.
@Composable
internal fun ActivatableListUI(
    title: String,
    defaultLabel: String,
    ids: List<String>,
    activeId: String?,
    deleteTitle: String,
    deleteText: (label: String) -> DisplayText,
    deleteDescription: (label: String) -> DisplayText,
    onDefaultClick: () -> Unit,
    onActivate: (id: String) -> Unit,
    onDelete: (id: String) -> Unit,
    onClose: () -> Unit,
    testTag: String,
    labelOf: (id: String) -> String = { it },
) {
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .rowBackground(active = activeId == null)
                        .clickable(onClick = onDefaultClick)
                        .height(56.dp)
                        .padding(horizontal = 12.dp)
                        .testTag("${testTag}Default"),
                ) {
                    Text(defaultLabel, modifier = Modifier.weight(1f))
                }
                ids.forEach { id ->
                    val label = labelOf(id)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .rowBackground(active = id == activeId),
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .wrapContentHeight(Alignment.CenterVertically)
                                .clickable { onActivate(id) }
                                .padding(horizontal = 12.dp)
                                .testTag("${testTag}Activate-$id"),
                        )
                        IconButton(
                            onClick = { pendingDeleteId = id },
                            modifier = Modifier.testTag("${testTag}Delete-$id"),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = Localized.text(deleteDescription(label)))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(Localized.text(Strings.button_close))
            }
        },
    )

    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(deleteTitle) },
            text = { Text(Localized.text(deleteText(labelOf(id)))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId = null
                        onDelete(id)
                    },
                    modifier = Modifier.testTag("${testTag}DeleteConfirm"),
                ) {
                    Text(Localized.text(Strings.button_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(Localized.text(Strings.button_cancel))
                }
            },
        )
    }
}

@Composable
private fun Modifier.rowBackground(active: Boolean): Modifier = this
    .semantics { selected = active }
    .background(
        if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        RoundedCornerShape(8.dp),
    )
