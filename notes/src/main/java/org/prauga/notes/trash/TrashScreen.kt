// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.trash

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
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
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.displayTitle

@Composable
internal fun TrashScreen(viewModel: TrashViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    val restored = stringResource(R.string.note_restored)
    LaunchedEffect(viewModel) { viewModel.restored.collect { snackbar.showSnackbar(restored) } }
    var chosen by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmEmpty by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val notes = (state as? UiState.Success)?.data.orEmpty()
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
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(TrashEvent.Retry) },
        ) { current ->
            TrashContent(current, listState, padding, onEvent) { chosen = it.id }
        }
    }
    notes.firstOrNull { it.id == chosen }?.let { note ->
        NoteActions(note, onEvent) { chosen = null }
    }
    if (confirmEmpty) EmptyTrashDialog(notes.size, onEvent) { confirmEmpty = false }
}

@Composable
private fun TrashContent(
    notes: List<Entry>,
    listState: LazyListState,
    padding: PaddingValues,
    onEvent: (TrashEvent) -> Unit,
    onChoose: (Entry) -> Unit,
) {
    val now = remember { Instant.now() }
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
                    notes.forEach { note ->
                        item { DeletedNoteRow(note, now, onEvent) { onChoose(note) } }
                    }
                }
            }
        }
    }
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

private const val PREVIEW_CHARS = 280
