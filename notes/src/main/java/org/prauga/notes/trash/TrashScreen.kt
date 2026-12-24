// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.trash

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import org.prauga.notes.R
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.ui.AppDimens

@Composable
internal fun TrashScreen(viewModel: TrashViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        UiState.Loading -> PvotLoadingContent()
        is UiState.Error ->
            PvotErrorContent(
                title = stringResource(R.string.error_title),
                message = stringResource(R.string.error_message),
                onRetry = { viewModel.onEvent(TrashEvent.Retry) },
            )
        is UiState.Success -> TrashContent(current.data, viewModel::onEvent, onBack)
    }
}

@Composable
private fun TrashContent(notes: List<Entry>, onEvent: (TrashEvent) -> Unit, onBack: () -> Unit) {
    var chosen by remember { mutableStateOf<Entry?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val now = remember { Instant.now() }
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.recently_deleted),
                onBack = onBack,
                compact = rememberPvotTopBarCompact(listState),
            ) {
                if (notes.isNotEmpty()) {
                    PvotTopBarAction(
                        icon = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.empty_trash),
                        onClick = { confirmEmpty = true },
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = PvotSpacing.L,
                    end = PvotSpacing.L,
                    top = padding.calculateTopPadding() + PvotSpacing.S,
                    bottom = padding.calculateBottomPadding() + PvotSpacing.L,
                ),
        ) {
            item {
                Text(
                    text = stringResource(R.string.trash_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = PvotSpacing.L, vertical = PvotSpacing.S),
                )
            }
            if (notes.isEmpty()) {
                item {
                    PvotEmptyContent(
                        message = stringResource(R.string.no_deleted_notes),
                        modifier = Modifier.padding(top = AppDimens.EmptyStateTop),
                    )
                }
            } else {
                item {
                    PvotListGroup {
                        notes.forEach { note -> item { DeletedNoteRow(note, now, onEvent) { chosen = note } } }
                    }
                }
            }
        }
    }
    chosen?.let { note -> NoteActions(note, onEvent) { chosen = null } }
    if (confirmEmpty) EmptyTrashDialog(notes.size, onEvent) { confirmEmpty = false }
}

@Composable
private fun DeletedNoteRow(
    note: Entry,
    now: Instant,
    onEvent: (TrashEvent) -> Unit,
    onClick: () -> Unit,
) {
    val days = note.deletedAt?.let { TrashPolicy.daysLeft(it, now) } ?: 0
    PvotListRow(
        title = note.displayTitle(),
        supportingText = pluralStringResource(R.plurals.days_left, days, days),
        trailing = {
            PvotIconButton(
                icon = painterResource(R.drawable.ic_restore),
                contentDescription = stringResource(R.string.restore),
                onClick = { onEvent(TrashEvent.Restore(note.id)) },
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun NoteActions(note: Entry, onEvent: (TrashEvent) -> Unit, onDismiss: () -> Unit) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = note.displayTitle(),
        message = note.description.take(PREVIEW_CHARS).takeIf { it.isNotBlank() },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.restore),
            style = PvotDialogActionStyle.Primary,
            onClick = {
                onEvent(TrashEvent.Restore(note.id))
                onDismiss()
            },
        )
        PvotDialogAction(
            label = stringResource(R.string.delete_forever),
            style = PvotDialogActionStyle.Destructive,
            onClick = {
                onEvent(TrashEvent.DeleteForever(note.id))
                onDismiss()
            },
        )
        PvotDialogAction(label = stringResource(R.string.cancel), onClick = onDismiss)
    }
}

@Composable
private fun EmptyTrashDialog(count: Int, onEvent: (TrashEvent) -> Unit, onDismiss: () -> Unit) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.empty_trash_title),
        message = pluralStringResource(R.plurals.empty_trash_message, count, count),
        destructive = true,
    ) {
        PvotDialogAction(
            label = stringResource(R.string.delete_forever),
            style = PvotDialogActionStyle.Destructive,
            onClick = {
                onEvent(TrashEvent.Empty)
                onDismiss()
            },
        )
        PvotDialogAction(label = stringResource(R.string.cancel), onClick = onDismiss)
    }
}

@Composable
private fun Entry.displayTitle(): String =
    summary.ifBlank { description.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }
        .ifBlank { stringResource(R.string.untitled_note) }

private const val PREVIEW_CHARS = 280
