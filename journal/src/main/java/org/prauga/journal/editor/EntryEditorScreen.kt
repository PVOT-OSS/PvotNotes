// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.editor

import android.content.Intent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.picker.PvotDatePickerDialog
import com.prauga.pvot.designsystem.components.picker.PvotTimePickerDialog
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.navigation.PvotTopBarMenu
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch
import org.prauga.journal.AttachmentImage
import org.prauga.journal.R
import org.prauga.journal.journals.JournalPicker
import org.prauga.notes.core.model.Attachment
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.PlainTextField
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.core.ui.TagChip
import org.prauga.notes.core.ui.markdown.MarkdownText

@Composable
internal fun EntryEditorScreen(
    viewModel: EntryEditorViewModel,
    fileOf: (Attachment) -> File?,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EntryEditorEffect.Closed -> onClose()
                is EntryEditorEffect.PhotoRemoved ->
                    launch {
                        val result =
                            snackbar.showSnackbar(
                                resources.getString(R.string.photo_removed),
                                actionLabel = resources.getString(R.string.undo),
                                duration = SnackbarDuration.Short,
                            )
                        if (result == SnackbarResult.ActionPerformed)
                            onEvent(EntryEditorEvent.RestorePhoto(effect.attachment, effect.index))
                    }
                is EntryEditorEffect.PhotosNotAdded ->
                    launch {
                        snackbar.showSnackbar(
                            resources.getQuantityString(
                                R.plurals.photos_not_added,
                                effect.count,
                                effect.count,
                            )
                        )
                    }
            }
        }
    }
    val loaded = (state as? UiState.Success)?.data
    var viewingUri by rememberSaveable { mutableStateOf<String?>(null) }
    val viewing = loaded?.attachments?.firstOrNull { it.uri == viewingUri }
    val scroll = rememberScrollState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = "", onBack = onClose, compact = true) {
                if (loaded != null) EditorActions(loaded, onEvent)
            }
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.open_error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(EntryEditorEvent.Retry) },
            notFoundMessage = stringResource(R.string.entry_deleted),
        ) { current ->
            EditorContent(
                state = current,
                onEvent = onEvent,
                fileOf = fileOf,
                onViewPhoto = { viewingUri = it.uri },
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
    if (viewing != null && loaded != null) {
        PhotoViewer(
            file = fileOf(viewing),
            label = photoLabel(loaded.attachments.indexOf(viewing), loaded.attachments.size),
            onClose = { viewingUri = null },
        )
    }
}

@Composable
private fun EditorActions(state: EntryEditorState, onEvent: (EntryEditorEvent) -> Unit) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.share)
    PvotTopBarAction(
        icon = painterResource(if (state.editing) R.drawable.ic_check else R.drawable.ic_edit),
        contentDescription = stringResource(if (state.editing) R.string.done else R.string.edit),
        onClick = { onEvent(EntryEditorEvent.SetEditing(!state.editing)) },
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
    if (state.saved || !state.blank) {
        PvotTopBarMenu(
            entries =
                listOf(
                    PvotMenuItem(
                        label = stringResource(R.string.delete),
                        onClick = { onEvent(EntryEditorEvent.Delete) },
                        icon = R.drawable.ic_delete,
                        destructive = true,
                    )
                ),
            contentDescription = stringResource(R.string.more_options),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorContent(
    state: EntryEditorState,
    onEvent: (EntryEditorEvent) -> Unit,
    fileOf: (Attachment) -> File?,
    onViewPhoto: (Attachment) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val pickPhotos =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris
            ->
            if (uris.isNotEmpty()) onEvent(EntryEditorEvent.AddPhotos(uris))
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PvotSpacing.M)) {
        if (state.editing) MomentChips(state, onEvent) else MomentLine(state.moment)
        if (state.editing) {
            val bodyFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) { if (state.focusBody) bodyFocus.requestFocus() }
            PlainTextField(
                value = state.title,
                onValueChange = { onEvent(EntryEditorEvent.SetTitle(it.replace("\n", ""))) },
                placeholder = stringResource(R.string.title),
                style = typography.headlineSmall.copy(color = colors.onSurface),
                imeAction = ImeAction.Next,
                onImeAction = { bodyFocus.requestFocus() },
                modifier = Modifier.fillMaxWidth(),
            )
            PlainTextField(
                value = state.body,
                onValueChange = { onEvent(EntryEditorEvent.SetBody(it)) },
                placeholder = stringResource(R.string.body),
                style = typography.bodyLarge.copy(color = colors.onSurface),
                modifier = Modifier.fillMaxWidth().focusRequester(bodyFocus),
            )
        } else {
            Column(
                Modifier.fillMaxWidth().clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.edit),
                ) {
                    onEvent(EntryEditorEvent.SetEditing(true))
                },
                verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
            ) {
                if (state.title.isNotBlank())
                    Text(state.title, style = typography.headlineSmall, color = colors.onSurface)
                if (state.body.isNotBlank()) {
                    MarkdownText(
                        markdown = state.body,
                        onToggleTask = { onEvent(EntryEditorEvent.ToggleTask(it)) },
                    )
                } else {
                    Text(
                        stringResource(R.string.body),
                        style = typography.bodyLarge,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            state.attachments.forEachIndexed { index, photo ->
                PhotoTile(
                    file = fileOf(photo),
                    index = index,
                    count = state.attachments.size,
                    onView = { onViewPhoto(photo) },
                    onRemove =
                        if (state.editing) {
                            { onEvent(EntryEditorEvent.RemovePhoto(photo)) }
                        } else {
                            null
                        },
                )
            }
            if (state.importing > 0) ImportingTile()
        }
        if (state.editing) {
            PvotButton(
                text = stringResource(R.string.add_photos),
                onClick = {
                    pickPhotos.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                style = PvotButtonStyle.Tonal,
                icon = painterResource(R.drawable.ic_add_photo),
            )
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
                            { onEvent(EntryEditorEvent.RemoveCategory(category)) }
                        } else {
                            null
                        },
                )
            }
        }
        if (state.editing) TagField(onEvent)

        state.lastModified?.let {
            val now = System.currentTimeMillis()
            Text(
                text =
                    if (now - it.toEpochMilli() < DateUtils.MINUTE_IN_MILLIS) {
                        stringResource(R.string.edited_just_now)
                    } else {
                        stringResource(
                            R.string.edited_at,
                            DateUtils.getRelativeTimeSpanString(
                                it.toEpochMilli(),
                                now,
                                DateUtils.MINUTE_IN_MILLIS,
                            ),
                        )
                    },
                style = typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MomentLine(moment: LocalDateTime) {
    val locale = LocalConfiguration.current.locales[0]
    Text(
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT)
            .withLocale(locale)
            .format(moment),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MomentChips(state: EntryEditorState, onEvent: (EntryEditorEvent) -> Unit) {
    val moment = state.moment
    val locale = LocalConfiguration.current.locales[0]
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickTime by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        AssistChip(
            onClick = { pickDate = true },
            label = {
                Text(
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                        .withLocale(locale)
                        .format(moment)
                )
            },
            leadingIcon = {
                Icon(painterResource(R.drawable.ic_event), null, Modifier.size(AppDimens.IconM))
            },
        )
        AssistChip(
            onClick = { pickTime = true },
            label = {
                Text(
                    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                        .withLocale(locale)
                        .format(moment)
                )
            },
            leadingIcon = {
                Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(AppDimens.IconM))
            },
        )
        if (state.journals.size > 1) {
            JournalPicker(
                journals = state.journals,
                selected = state.journalId,
                onSelect = { onEvent(EntryEditorEvent.SetJournal(it)) },
            )
        }
    }
    PvotDatePickerDialog(
        visible = pickDate,
        initial = moment.toLocalDate(),
        onDismiss = { pickDate = false },
        onConfirm = {
            onEvent(EntryEditorEvent.SetDate(it))
            pickDate = false
        },
        title = stringResource(R.string.entry_date),
    )
    PvotTimePickerDialog(
        visible = pickTime,
        initial = moment.toLocalTime(),
        onDismiss = { pickTime = false },
        onConfirm = {
            onEvent(EntryEditorEvent.SetTime(it))
            pickTime = false
        },
        title = stringResource(R.string.entry_time),
    )
}

@Composable
private fun TagField(onEvent: (EntryEditorEvent) -> Unit) {
    var newTag by rememberSaveable { mutableStateOf("") }
    PlainTextField(
        value = newTag,
        onValueChange = { value ->
            if (value.endsWith(',')) {
                onEvent(EntryEditorEvent.AddCategory(value.dropLast(1)))
                newTag = ""
            } else {
                newTag = value
            }
        },
        placeholder = stringResource(R.string.add_tag),
        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.primary),
        singleLine = true,
        capitalization = KeyboardCapitalization.None,
        imeAction = ImeAction.Done,
        onImeAction = {
            onEvent(EntryEditorEvent.AddCategory(newTag))
            newTag = ""
        },
        modifier = Modifier.widthIn(min = AppDimens.TagFieldMin).padding(vertical = PvotSpacing.XS),
    )
}

private fun shareText(title: String, body: String): String =
    listOf(title, body).filter { it.isNotBlank() }.joinToString("\n\n")

@Composable
private fun photoLabel(index: Int, count: Int): String =
    stringResource(R.string.photo_of, index + 1, count)

@Composable
private fun PhotoTile(
    file: File?,
    index: Int,
    count: Int,
    onView: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    Box(Modifier.size(AppDimens.PhotoTile)) {
        AttachmentImage(
            file = file,
            contentDescription = photoLabel(index, count),
            maxPx = 360,
            modifier =
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(AppDimens.PhotoCorner))
                    .clickable(onClickLabel = stringResource(R.string.view_photo), onClick = onView),
        )
        if (onRemove != null) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .size(AppDimens.TouchTarget)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(AppDimens.PhotoRemoveBadge)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.remove_photo, index + 1, count),
                        Modifier.size(AppDimens.IconS),
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportingTile() {
    val label = stringResource(R.string.adding_photos)
    Box(
        Modifier.size(AppDimens.PhotoTile)
            .clip(RoundedCornerShape(AppDimens.PhotoCorner))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun PhotoViewer(file: File?, label: String, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.close),
                    onClick = onClose,
                )
        ) {
            AttachmentImage(
                file = file,
                contentDescription = label,
                maxPx = 2048,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            PvotIconButton(
                icon = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.close),
                onClick = onClose,
                modifier =
                    Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(PvotSpacing.S),
            )
        }
    }
}
