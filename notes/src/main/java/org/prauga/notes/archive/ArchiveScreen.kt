// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.archive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.notes.R
import org.prauga.notes.core.model.Entry
import org.prauga.notes.displayTitle

@Composable
internal fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        UiState.Loading -> PvotLoadingContent()
        is UiState.Error ->
            PvotErrorContent(
                title = stringResource(R.string.error_title),
                message = stringResource(R.string.error_message),
                onRetry = { viewModel.onEvent(ArchiveEvent.Retry) },
            )
        is UiState.Success -> ArchiveContent(current.data, viewModel::onEvent, onBack, onOpenNote)
    }
}

@Composable
private fun ArchiveContent(
    notes: List<Entry>,
    onEvent: (ArchiveEvent) -> Unit,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.archive),
                onBack = onBack,
                compact = rememberPvotTopBarCompact(listState),
            )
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
                    text = stringResource(R.string.archive_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = PvotSpacing.L, vertical = PvotSpacing.S),
                )
            }
            if (notes.isNotEmpty()) {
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
}
