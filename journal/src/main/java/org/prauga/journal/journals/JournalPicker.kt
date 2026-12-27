// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.journals

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.prauga.journal.R
import org.prauga.notes.core.model.EntryCollection
import org.prauga.notes.core.ui.AppDimens

@Composable
internal fun JournalPicker(
    journals: List<EntryCollection>,
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val current = journals.firstOrNull { it.id == selected }
    Box(modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(current?.name.orEmpty()) },
            leadingIcon = {
                JournalMark(
                    icon = current?.icon,
                    color = current?.color,
                    dotSize = AppDimens.IconS,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            trailingIcon = {
                Icon(
                    painterResource(R.drawable.ic_arrow_drop_down),
                    stringResource(R.string.choose_journal),
                    Modifier.size(AppDimens.IconM),
                )
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            journals.forEach { journal ->
                DropdownMenuItem(
                    text = { Text(journal.name) },
                    leadingIcon = {
                        JournalMark(
                            icon = journal.icon,
                            color = journal.color,
                            dotSize = AppDimens.IconS,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    onClick = {
                        onSelect(journal.id)
                        expanded = false
                    },
                )
            }
        }
    }
}
