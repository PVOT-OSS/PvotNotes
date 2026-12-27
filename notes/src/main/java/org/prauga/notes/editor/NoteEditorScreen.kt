// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.editor

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotMenuSeparator
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.PvotTopBarMenu
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import kotlinx.coroutines.delay
import org.prauga.notes.R
import org.prauga.notes.core.model.EntryCollection
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.EntryColorRow
import org.prauga.notes.core.ui.PlainTextField
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.core.ui.TagChip
import org.prauga.notes.core.ui.markdown.MarkdownText

@Composable
internal fun NoteEditorScreen(viewModel: NoteEditorViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NoteEditorEffect.Closed -> onClose()
            }
        }
    }
    val onEvent = viewModel::onEvent
    val loaded = (state as? UiState.Success)?.data
    val scroll = rememberScrollState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = "", onBack = onClose, compact = true) {
                if (loaded != null) EditorActions(loaded, onEvent)
            }
        }
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.open_error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(NoteEditorEvent.Retry) },
            notFoundMessage = stringResource(R.string.note_deleted),
        ) { current ->
            EditorContent(
                state = current,
                onEvent = onEvent,
                modifier =
                    Modifier.fillMaxSize()
                        .imePadding()
                        .verticalScroll(scroll)
                        .padding(
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        )
                        .padding(horizontal = AppDimens.ScreenGutter, vertical = PvotSpacing.S),
            )
        }
    }
}

@Composable
private fun EditorActions(state: NoteEditorState, onEvent: (NoteEditorEvent) -> Unit) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.share)
    PvotTopBarAction(
        icon = painterResource(if (state.editing) R.drawable.ic_check else R.drawable.ic_edit),
        contentDescription = stringResource(if (state.editing) R.string.done else R.string.edit),
        onClick = { onEvent(NoteEditorEvent.SetEditing(!state.editing)) },
    )
    PvotTopBarAction(
        icon = painterResource(R.drawable.ic_share),
        contentDescription = shareTitle,
        enabled = state.title.isNotBlank() || state.body.isNotBlank(),
        onClick = {
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, shareText(state.title, state.body))
            if (state.title.isNotBlank()) send.putExtra(Intent.EXTRA_SUBJECT, state.title)
            context.startActivity(Intent.createChooser(send, shareTitle))
        },
    )
    PvotTopBarMenu(
        entries =
            buildList {
                if (!state.archived) {
                    add(
                        PvotMenuItem(
                            label =
                                stringResource(if (state.pinned) R.string.unpin else R.string.pin),
                            onClick = { onEvent(NoteEditorEvent.TogglePin) },
                            icon =
                                if (state.pinned) R.drawable.ic_push_pin
                                else R.drawable.ic_push_pin_outline,
                        )
                    )
                }
                add(
                    PvotMenuItem(
                        label =
                            stringResource(
                                if (state.archived) R.string.unarchive else R.string.archive
                            ),
                        onClick = { onEvent(NoteEditorEvent.SetArchived(!state.archived)) },
                        icon =
                            if (state.archived) R.drawable.ic_unarchive else R.drawable.ic_archive,
                    )
                )
                add(PvotMenuSeparator)
                add(
                    PvotMenuItem(
                        label = stringResource(R.string.delete),
                        onClick = { onEvent(NoteEditorEvent.Delete) },
                        icon = R.drawable.ic_delete,
                        destructive = true,
                    )
                )
            },
        contentDescription = stringResource(R.string.more_options),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorContent(
    state: NoteEditorState,
    onEvent: (NoteEditorEvent) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(modifier = modifier) {
        val titleFocus = remember { FocusRequester() }
        val bodyFocus = remember { FocusRequester() }
        if (state.editing) {
            LaunchedEffect(Unit) {
                if (state.focusTitle) titleFocus.requestFocus() else bodyFocus.requestFocus()
            }
            PlainTextField(
                value = state.title,
                onValueChange = { value ->
                    onEvent(NoteEditorEvent.SetTitle(value.replace("\n", "")))
                    if (value.contains('\n')) bodyFocus.requestFocus()
                },
                placeholder = stringResource(R.string.title),
                style = typography.headlineSmall.copy(color = colors.onSurface),
                imeAction = ImeAction.Next,
                onImeAction = { bodyFocus.requestFocus() },
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )
            Spacer(Modifier.height(PvotSpacing.M))
            PlainTextField(
                value = state.body,
                onValueChange = { onEvent(NoteEditorEvent.SetBody(it)) },
                placeholder = stringResource(R.string.note),
                style = typography.bodyLarge.copy(color = colors.onSurface),
                modifier =
                    Modifier.fillMaxWidth()
                        .focusRequester(bodyFocus)
                        .padding(bottom = AppDimens.BlockGap),
            )
        } else {
            val startEditing = { onEvent(NoteEditorEvent.SetEditing(true)) }
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClickLabel = stringResource(R.string.edit),
                            onClick = startEditing,
                        )
                        .padding(bottom = AppDimens.BlockGap)
            ) {
                if (state.title.isNotBlank()) {
                    Text(state.title, style = typography.headlineSmall, color = colors.onSurface)
                    Spacer(Modifier.height(PvotSpacing.M))
                }
                if (state.body.isNotBlank()) {
                    MarkdownText(
                        markdown = state.body,
                        onToggleTask = { onEvent(NoteEditorEvent.ToggleTask(it)) },
                    )
                } else {
                    Text(
                        stringResource(R.string.note),
                        style = typography.bodyLarge,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
        ) {
            state.categories.forEach { category ->
                TagChip(
                    name = category,
                    onRemove =
                        if (state.editing) {
                            { onEvent(NoteEditorEvent.RemoveCategory(category)) }
                        } else {
                            null
                        },
                )
            }
        }
        if (state.editing) {
            EditorMetadata(state, onEvent)
        }
        state.lastModified?.let { EditedLabel(it) }
    }
}

@Composable
private fun EditorMetadata(state: NoteEditorState, onEvent: (NoteEditorEvent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column {
        if (state.collections.size > 1) {
            CollectionPicker(
                collections = state.collections,
                selected = state.collectionId,
                onSelect = { onEvent(NoteEditorEvent.SetCollection(it)) },
                modifier = Modifier.padding(top = PvotSpacing.M),
            )
        }
        EntryColorRow(
            selected = state.color,
            onSelect = { onEvent(NoteEditorEvent.SetColor(it)) },
            modifier = Modifier.padding(top = PvotSpacing.M, bottom = PvotSpacing.XS),
        )
        var newTag by rememberSaveable { mutableStateOf("") }
        PlainTextField(
            value = newTag,
            onValueChange = { value ->
                if (value.endsWith(',')) {
                    onEvent(NoteEditorEvent.AddCategory(value.dropLast(1)))
                    newTag = ""
                } else {
                    newTag = value
                }
            },
            placeholder = stringResource(R.string.add_tag),
            style = typography.bodyMedium.copy(color = colors.primary),
            singleLine = true,
            capitalization = KeyboardCapitalization.None,
            imeAction = ImeAction.Done,
            onImeAction = {
                onEvent(NoteEditorEvent.AddCategory(newTag))
                newTag = ""
            },
            modifier =
                Modifier.widthIn(min = AppDimens.TagFieldMin).padding(vertical = PvotSpacing.S),
        )
    }
}

@Composable
private fun EditedLabel(edited: Instant) {
    val now by
        produceState(System.currentTimeMillis()) {
            while (true) {
                delay(DateUtils.MINUTE_IN_MILLIS)
                value = System.currentTimeMillis()
            }
        }
    Spacer(Modifier.height(PvotSpacing.S))
    Text(
        text =
            if (now - edited.toEpochMilli() < DateUtils.MINUTE_IN_MILLIS) {
                stringResource(R.string.edited_just_now)
            } else {
                stringResource(
                    R.string.edited_at,
                    DateUtils.getRelativeTimeSpanString(
                        edited.toEpochMilli(),
                        now,
                        DateUtils.MINUTE_IN_MILLIS,
                    ),
                )
            },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CollectionPicker(
    collections: List<EntryCollection>,
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val current = collections.firstOrNull { it.id == selected }
    Box(modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(current?.name.orEmpty()) },
            leadingIcon = {
                Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(AppDimens.IconM))
            },
            trailingIcon = {
                Icon(
                    painterResource(R.drawable.ic_arrow_drop_down),
                    stringResource(R.string.collection),
                    Modifier.size(AppDimens.IconM),
                )
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            collections.forEach { collection ->
                DropdownMenuItem(
                    text = { Text(collection.name) },
                    onClick = {
                        onSelect(collection.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun shareText(title: String, body: String): String =
    listOf(title, body).filter { it.isNotBlank() }.joinToString("\n\n")
