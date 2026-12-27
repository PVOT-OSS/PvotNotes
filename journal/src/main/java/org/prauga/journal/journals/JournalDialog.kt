// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.journals

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.journal.R
import org.prauga.notes.core.data.CollectionCount
import org.prauga.notes.core.ui.EntryColorRow

@Composable
internal fun JournalDialog(
    current: CollectionCount?,
    canDelete: Boolean,
    onSave: (name: String, icon: String?, color: Int?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var icon by rememberSaveable(current?.id) { mutableStateOf(current?.icon.orEmpty()) }
    var color by rememberSaveable(current?.id) { mutableStateOf(current?.color) }
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title =
            stringResource(if (current == null) R.string.new_journal else R.string.edit_journal),
        content = {
            PvotTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.journal_name),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            PvotTextField(
                value = icon,
                onValueChange = { icon = firstGrapheme(it) },
                label = stringResource(R.string.journal_emoji),
                supportingText = stringResource(R.string.journal_emoji_hint),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = PvotSpacing.M),
            )
            EntryColorRow(
                selected = color,
                onSelect = { color = it },
                modifier = Modifier.padding(top = PvotSpacing.M),
            )
        },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.save),
            style = PvotDialogActionStyle.Primary,
            enabled = name.isNotBlank(),
            onClick = {
                onSave(name, icon.ifEmpty { null }, color)
                onDismiss()
            },
        )
        if (current != null && canDelete) {
            PvotDialogAction(
                label = stringResource(R.string.delete),
                style = PvotDialogActionStyle.Destructive,
                onClick = {
                    onDismiss()
                    onDelete()
                },
            )
        }
        PvotDialogAction(label = stringResource(R.string.cancel), onClick = onDismiss)
    }
}

@Composable
internal fun DeleteJournalDialog(
    journal: CollectionCount,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.delete_journal_title, journal.name),
        message =
            if (journal.count == 0) {
                stringResource(R.string.delete_empty_journal_message)
            } else {
                pluralStringResource(R.plurals.delete_journal_message, journal.count, journal.count)
            },
        destructive = true,
    ) {
        PvotDialogAction(
            label = stringResource(R.string.delete),
            style = PvotDialogActionStyle.Destructive,
            onClick = {
                onDelete()
                onDismiss()
            },
        )
        PvotDialogAction(label = stringResource(R.string.cancel), onClick = onDismiss)
    }
}
