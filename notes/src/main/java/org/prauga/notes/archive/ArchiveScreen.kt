// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.archive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlinx.coroutines.flow.filterNotNull
import org.prauga.notes.R
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.displayTitle
import org.prauga.notes.notice.NoteNotice

@Composable
internal fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    val unarchivedMessage = stringResource(R.string.note_unarchived)
    val trashedMessage = stringResource(R.string.note_moved_to_trash)
    val undo = stringResource(R.string.undo)
    LaunchedEffect(viewModel) {
        viewModel.unarchived.collect { id ->
            val result = snackbar.showSnackbar(unarchivedMessage, actionLabel = undo)
            if (result == SnackbarResult.ActionPerformed) onEvent(ArchiveEvent.Rearchive(id))
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.notice.filterNotNull().collect { notice ->
            if (notice !is NoteNotice.Trashed) return@collect
            onEvent(ArchiveEvent.NoticeShown(notice))
            val result = snackbar.showSnackbar(trashedMessage, actionLabel = undo)
            if (result == SnackbarResult.ActionPerformed) {
                onEvent(ArchiveEvent.RestoreTrashed(notice.id))
            }
        }
    }
    val listState = rememberLazyListState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.archive),
                onBack = onBack,
                compact = rememberPvotTopBarCompact(listState),
            )
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(ArchiveEvent.Retry) },
        ) { notes ->
            ArchiveContent(notes, listState, padding, onEvent, onOpenNote)
        }
    }
}

@Composable
private fun ArchiveContent(
    notes: List<Entry>,
    listState: LazyListState,
    padding: PaddingValues,
    onEvent: (ArchiveEvent) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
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
                text = stringResource(R.string.archive_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = PvotSpacing.L, vertical = PvotSpacing.S),
            )
        }
        if (notes.isEmpty()) {
            item {
                PvotEmptyContent(
                    message = stringResource(R.string.no_archived_notes),
                    modifier = Modifier.fillMaxWidth().padding(top = AppDimens.EmptyStateTop),
                )
            }
        } else {
            item {
                PvotListGroup {
                    notes.forEach { note ->
                        item {
                            PvotListRow(
                                title = note.displayTitle(),
                                supportingText =
                                    note.description.lineSequence().firstOrNull {
                                        it.isNotBlank() && it.trim() != note.summary
                                    },
                                trailing = {
                                    PvotIconButton(
                                        icon = painterResource(R.drawable.ic_unarchive),
                                        contentDescription = stringResource(R.string.unarchive),
                                        onClick = { onEvent(ArchiveEvent.Unarchive(note.id)) },
                                    )
                                },
                                onClick = { onOpenNote(note.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
