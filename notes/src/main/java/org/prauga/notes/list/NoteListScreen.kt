// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.list

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotSectionHeader
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotCardDefaults
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotMenuSeparator
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSearchField
import com.prauga.pvot.designsystem.components.PvotSheetItem
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotFab
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.PvotTopBarMenu
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlinx.coroutines.flow.filterNotNull
import org.prauga.notes.R
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.core.ui.entryContainerColor
import org.prauga.notes.core.ui.markdown.MarkdownText
import org.prauga.notes.notice.NoteNotice

@Composable
internal fun NoteListScreen(
    viewModel: NoteListViewModel,
    onOpenNote: (Long) -> Unit,
    onNewNote: (Long?) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val trashedMessage = stringResource(R.string.note_moved_to_trash)
    val archivedMessage = stringResource(R.string.note_archived)
    val addedMessage = stringResource(R.string.note_added)
    val undo = stringResource(R.string.undo)
    val open = stringResource(R.string.open)
    LaunchedEffect(viewModel) {
        viewModel.notice.filterNotNull().collect { notice ->
            viewModel.onEvent(NoteListEvent.NoticeShown(notice))
            val result =
                snackbar.showSnackbar(
                    when (notice) {
                        is NoteNotice.Trashed -> trashedMessage
                        is NoteNotice.Archived -> archivedMessage
                    },
                    actionLabel = undo,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onEvent(NoteListEvent.Undo(notice))
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.added.collect { id ->
            val result =
                snackbar.showSnackbar(
                    addedMessage,
                    actionLabel = open,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) onOpenNote(id)
        }
    }
    val loaded = (state as? UiState.Success)?.data
    val onEvent = viewModel::onEvent
    BackHandler(enabled = loaded?.searching == true) { onEvent(NoteListEvent.SetSearching(false)) }
    var sorting by rememberSaveable { mutableStateOf(false) }
    if (sorting && loaded != null) SortSheet(loaded.sort, onEvent) { sorting = false }
    val gridState = rememberLazyStaggeredGridState()
    val compact = rememberPvotTopBarCompact(gridState)

    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = stringResource(R.string.app_name), compact = compact) {
                if (loaded != null) {
                    NoteListActions(
                        state = loaded,
                        onEvent = onEvent,
                        onSort = { sorting = true },
                        onOpenCollections = onOpenCollections,
                        onOpenArchive = onOpenArchive,
                        onOpenTrash = onOpenTrash,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
        floatingAction = {
            PvotFab(
                icon = painterResource(R.drawable.ic_add),
                onClick = { onNewNote(loaded?.selectedCollection) },
                contentDescription = stringResource(R.string.new_note),
                text = stringResource(R.string.new_note),
            )
        },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(NoteListEvent.Retry) },
        ) { current ->
            NoteListContent(current, gridState, padding, onEvent, onOpenNote)
        }
    }
}

@Composable
private fun NoteListActions(
    state: NoteListState,
    onEvent: (NoteListEvent) -> Unit,
    onSort: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    PvotTopBarAction(
        icon = painterResource(if (state.searching) R.drawable.ic_close else R.drawable.ic_search),
        contentDescription =
            stringResource(if (state.searching) R.string.close_search else R.string.search),
        onClick = { onEvent(NoteListEvent.SetSearching(!state.searching)) },
    )
    PvotTopBarAction(
        icon = painterResource(R.drawable.ic_folder),
        contentDescription = stringResource(R.string.collections),
        onClick = onOpenCollections,
    )
    PvotTopBarMenu(
        entries =
            listOf(
                PvotMenuItem(
                    label = stringResource(R.string.sort),
                    onClick = onSort,
                    icon = R.drawable.ic_sort,
                ),
                PvotMenuItem(
                    label =
                        stringResource(
                            if (state.layout == NoteLayout.GRID) R.string.show_as_list
                            else R.string.show_as_grid
                        ),
                    onClick = { onEvent(NoteListEvent.ToggleLayout) },
                    icon =
                        if (state.layout == NoteLayout.GRID) R.drawable.ic_view_list
                        else R.drawable.ic_grid_view,
                ),
                PvotMenuSeparator,
                PvotMenuItem(
                    label = stringResource(R.string.archive),
                    onClick = onOpenArchive,
                    icon = R.drawable.ic_archive,
                ),
                PvotMenuItem(
                    label = stringResource(R.string.recently_deleted),
                    onClick = onOpenTrash,
                    icon = R.drawable.ic_delete,
                ),
                PvotMenuSeparator,
                PvotMenuItem(
                    label = stringResource(R.string.settings),
                    onClick = onOpenSettings,
                    icon = R.drawable.ic_settings,
                ),
            ),
        contentDescription = stringResource(R.string.more_options),
    )
}

@Composable
private fun NoteListContent(
    state: NoteListState,
    gridState: LazyStaggeredGridState,
    padding: PaddingValues,
    onEvent: (NoteListEvent) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val columns =
        if (state.layout == NoteLayout.GRID) StaggeredGridCells.Adaptive(AppDimens.GridCell)
        else StaggeredGridCells.Fixed(1)
    LazyVerticalStaggeredGrid(
        columns = columns,
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = PvotSpacing.L,
                end = PvotSpacing.L,
                top = padding.calculateTopPadding() + PvotSpacing.S,
                bottom = padding.calculateBottomPadding() + AppDimens.FabClearance,
            ),
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.M),
        verticalItemSpacing = PvotSpacing.M,
    ) {
        if (state.searching) {
            item(span = StaggeredGridItemSpan.FullLine) {
                val focusRequester = remember { FocusRequester() }
                var focused by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (!focused) {
                        focusRequester.requestFocus()
                        focused = true
                    }
                }
                val keyboard = LocalSoftwareKeyboardController.current
                PvotSearchField(
                    query = state.query,
                    onQueryChange = { onEvent(NoteListEvent.SetQuery(it)) },
                    placeholder = stringResource(R.string.search_notes),
                    onSearch = { keyboard?.hide() },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
        }
        if (!state.searching) {
            item(span = StaggeredGridItemSpan.FullLine) {
                QuickAdd(onAdd = { onEvent(NoteListEvent.QuickAdd(it)) })
            }
        }
        if (state.collections.size > 1) {
            item(span = StaggeredGridItemSpan.FullLine) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
                    item {
                        FilterChip(
                            selected = state.selectedCollection == null,
                            onClick = { onEvent(NoteListEvent.SelectCollection(null)) },
                            label = { Text(stringResource(R.string.all_collections)) },
                            leadingIcon = {
                                Icon(
                                    painterResource(R.drawable.ic_folder),
                                    null,
                                    Modifier.size(AppDimens.IconS),
                                )
                            },
                        )
                    }
                    items(state.collections, key = { it.id }) { collection ->
                        FilterChip(
                            selected = state.selectedCollection == collection.id,
                            onClick = {
                                onEvent(
                                    NoteListEvent.SelectCollection(
                                        if (state.selectedCollection == collection.id) null
                                        else collection.id
                                    )
                                )
                            },
                            label = { Text(collection.name) },
                        )
                    }
                }
            }
        }
        if (state.categories.isNotEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
                    item {
                        FilterChip(
                            selected = state.selectedCategory == null,
                            onClick = { onEvent(NoteListEvent.SelectCategory(null)) },
                            label = { Text(stringResource(R.string.all_notes)) },
                        )
                    }
                    items(state.categories) { category ->
                        FilterChip(
                            selected = state.selectedCategory == category,
                            onClick = {
                                onEvent(
                                    NoteListEvent.SelectCategory(
                                        if (state.selectedCategory == category) null else category
                                    )
                                )
                            },
                            label = { Text(category) },
                        )
                    }
                }
            }
        }
        if (state.notes.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine) {
                PvotEmptyContent(
                    message =
                        stringResource(
                            when {
                                state.query.isNotBlank() || state.selectedCategory != null ->
                                    R.string.no_matching_notes
                                state.selectedCollection != null -> R.string.no_notes_in_collection
                                else -> R.string.no_notes
                            }
                        ),
                    modifier = Modifier.padding(top = AppDimens.EmptyStateTop),
                )
            }
        }
        val (pinned, others) = state.notes.partition { it.pinned }
        val sectioned = pinned.isNotEmpty() && others.isNotEmpty()
        if (sectioned) sectionHeader(R.string.pinned_section)
        items(pinned, key = { it.id }) { note ->
            NoteCard(note, Modifier.animateItem(), onClick = { onOpenNote(note.id) })
        }
        if (sectioned) sectionHeader(R.string.others_section)
        items(others, key = { it.id }) { note ->
            NoteCard(note, Modifier.animateItem(), onClick = { onOpenNote(note.id) })
        }
    }
}

private fun LazyStaggeredGridScope.sectionHeader(@StringRes title: Int) {
    item(key = title, span = StaggeredGridItemSpan.FullLine) {
        PvotSectionHeader(
            title = stringResource(title),
            modifier =
                Modifier.padding(horizontal = PvotSpacing.S)
                    .padding(top = PvotSpacing.S)
                    .semantics { heading() },
        )
    }
}

@Composable
private fun NoteCard(note: Entry, modifier: Modifier, onClick: () -> Unit) {
    PvotCard(
        onClick = onClick,
        colors =
            note.color?.let { PvotCardDefaults.colors(containerColor = entryContainerColor(it)) }
                ?: PvotCardDefaults.colors(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(PvotSpacing.L)) {
            if (note.summary.isNotBlank() || note.pinned) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = note.summary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (note.pinned) {
                        Icon(
                            painterResource(R.drawable.ic_push_pin),
                            contentDescription = stringResource(R.string.pinned),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(AppDimens.IconM),
                        )
                    }
                }
            }
            if (note.summary.isNotBlank() && note.description.isNotBlank())
                Spacer(Modifier.height(PvotSpacing.S))
            if (note.description.isNotBlank()) {
                MarkdownText(
                    markdown = note.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxBlocks = 6,
                )
            }
            if (note.categories.isNotEmpty()) {
                Spacer(Modifier.height(PvotSpacing.S))
                Text(
                    text = note.categories.joinToString("  ") { "#$it" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickAdd(onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val submit = {
        onAdd(text)
        text = ""
    }
    PvotTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = stringResource(R.string.quick_note),
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        trailingIcon =
            if (text.isNotBlank()) {
                {
                    PvotIconButton(
                        icon = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.add_note),
                        onClick = submit,
                    )
                }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SortSheet(current: NoteSort, onEvent: (NoteListEvent) -> Unit, onDismiss: () -> Unit) {
    PvotBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.sort),
    ) {
        NoteSort.entries.forEach { sort ->
            PvotSheetItem(
                title = stringResource(sort.label),
                modifier = Modifier.semantics { selected = sort == current },
                icon =
                    if (sort == current) {
                        { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    onEvent(NoteListEvent.SetSort(sort))
                    onDismiss()
                },
            )
        }
    }
}
