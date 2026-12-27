// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.button.PvotFab
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.notes.R
import org.prauga.notes.core.data.CollectionCount
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.EntryColorRow
import org.prauga.notes.core.ui.StateContent

@Composable
internal fun CollectionsScreen(viewModel: CollectionsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.collections),
                onBack = onBack,
                compact = rememberPvotTopBarCompact(listState),
            )
        },
        floatingAction = {
            PvotFab(
                icon = painterResource(R.drawable.ic_add),
                onClick = { editing = NEW_COLLECTION },
                contentDescription = stringResource(R.string.new_collection),
                text = stringResource(R.string.new_collection),
            )
        },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(CollectionsEvent.Retry) },
        ) { collections ->
            CollectionList(collections, listState, padding, onEdit = { editing = it })
            editing?.let { id ->
                CollectionDialog(
                    current = collections.firstOrNull { it.id == id },
                    canDelete = collections.size > 1,
                    onSave = { name, color -> onEvent(CollectionsEvent.Save(id, name, color)) },
                    onDelete = { deleting = id },
                    onDismiss = { editing = null },
                )
            }
            deleting?.let { id ->
                collections
                    .firstOrNull { it.id == id }
                    ?.let { collection ->
                        DeleteCollectionDialog(
                            collection = collection,
                            onDelete = { onEvent(CollectionsEvent.Delete(collection.id)) },
                            onDismiss = { deleting = null },
                        )
                    }
            }
        }
    }
}

@Composable
private fun CollectionList(
    collections: List<CollectionCount>,
    listState: LazyListState,
    padding: PaddingValues,
    onEdit: (Long) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = PvotSpacing.L,
                end = PvotSpacing.L,
                top = padding.calculateTopPadding() + PvotSpacing.S,
                bottom = padding.calculateBottomPadding() + AppDimens.FabClearance,
            ),
    ) {
        item {
            PvotListGroup {
                collections.forEach { collection ->
                    item {
                        PvotListRow(
                            title = collection.name,
                            supportingText =
                                pluralStringResource(
                                    R.plurals.note_count,
                                    collection.count,
                                    collection.count,
                                ),
                            leading = {
                                Box(
                                    Modifier.size(AppDimens.IconL)
                                        .background(
                                            collection.color?.let(::Color)
                                                ?: MaterialTheme.colorScheme.outline,
                                            CircleShape,
                                        )
                                )
                            },
                            onClick = { onEdit(collection.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionDialog(
    current: CollectionCount?,
    canDelete: Boolean,
    onSave: (String, Int?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var color by rememberSaveable(current?.id) { mutableStateOf(current?.color) }
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title =
            stringResource(
                if (current == null) R.string.new_collection else R.string.edit_collection
            ),
        content = {
            PvotTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.collection_name),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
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
                onSave(name, color)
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
private fun DeleteCollectionDialog(
    collection: CollectionCount,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.delete_collection_title, collection.name),
        message =
            pluralStringResource(
                R.plurals.delete_collection_message,
                collection.count,
                collection.count,
            ),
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

private const val NEW_COLLECTION = 0L
