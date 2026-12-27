// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotMenuSeparator
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotFab
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarMenu
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.filterNotNull
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.StateContent
import org.prauga.reminders.R
import org.prauga.reminders.taskTitle

@Composable
internal fun TaskListScreen(
    viewModel: TaskListViewModel,
    onOpenTask: (Long) -> Unit,
    onNewTask: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    TaskListMessages(viewModel, snackbar)
    val listState = rememberLazyListState()
    val compact = rememberPvotTopBarCompact(listState)
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = stringResource(R.string.app_name), compact = compact) {
                PvotTopBarMenu(
                    entries =
                        listOf(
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
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
        floatingAction = {
            PvotFab(
                icon = painterResource(R.drawable.ic_add),
                onClick = onNewTask,
                contentDescription = stringResource(R.string.new_reminder),
                text = stringResource(R.string.new_reminder),
            )
        },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(TaskListEvent.Retry) },
        ) { current ->
            TaskListContent(current, listState, padding, onEvent, onOpenTask)
        }
    }
}

@Composable
private fun TaskListMessages(viewModel: TaskListViewModel, snackbar: SnackbarHostState) {
    val trashedMessage = stringResource(R.string.task_moved_to_trash)
    val doneMessage = stringResource(R.string.marked_done)
    val untitledMessage = stringResource(R.string.untitled_not_saved)
    val undo = stringResource(R.string.undo)
    LaunchedEffect(viewModel) {
        viewModel.trashed.filterNotNull().collect { id ->
            viewModel.onEvent(TaskListEvent.TrashNoticeShown(id))
            val result =
                snackbar.showSnackbar(
                    trashedMessage,
                    actionLabel = undo,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onEvent(TaskListEvent.UndoTrash(id))
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.discardedUntitled.collect { discarded ->
            if (!discarded) return@collect
            viewModel.onEvent(TaskListEvent.DiscardedUntitledShown)
            snackbar.showSnackbar(untitledMessage)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.markedDone.collect { previous ->
            val result =
                snackbar.showSnackbar(
                    doneMessage,
                    actionLabel = undo,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onEvent(TaskListEvent.UndoDone(previous))
            }
        }
    }
}

@Composable
private fun TaskListContent(
    state: TaskListState,
    listState: LazyListState,
    padding: PaddingValues,
    onEvent: (TaskListEvent) -> Unit,
    onOpenTask: (Long) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
    ) {
        item { QuickAdd(onAdd = { onEvent(TaskListEvent.QuickAdd(it)) }) }
        if (state.sections.none { it.first != Section.COMPLETED }) {
            item {
                PvotEmptyContent(
                    message = stringResource(R.string.no_reminders),
                    modifier = Modifier.fillMaxWidth().padding(top = AppDimens.EmptyStateTop),
                )
            }
        }
        state.sections.forEach { (section, rows) ->
            val completed = section == Section.COMPLETED
            item(key = "header-$section", contentType = SECTION_HEADER) {
                SectionHeader(
                    title =
                        when (section) {
                            Section.OVERDUE -> stringResource(R.string.section_overdue)
                            Section.TODAY -> stringResource(R.string.section_today)
                            Section.UPCOMING -> stringResource(R.string.section_upcoming)
                            Section.NO_DATE -> stringResource(R.string.section_no_date)
                            Section.COMPLETED ->
                                stringResource(R.string.section_completed, rows.size)
                        },
                    expanded = if (completed) state.showCompleted else null,
                    onToggle = { onEvent(TaskListEvent.ToggleCompleted) },
                )
            }
            if (!completed || state.showCompleted) {
                items(rows, key = { it.task.id }, contentType = { TASK_ROW }) { row ->
                    Box(Modifier.animateItem()) {
                        TaskRowCard(
                            row = row,
                            overdue = section == Section.OVERDUE,
                            now = state.now,
                            onToggle = {
                                onEvent(
                                    TaskListEvent.SetDone(row.task.id, row.task.completed == null)
                                )
                            },
                            onOpen = { onOpenTask(row.task.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, expanded: Boolean?, onToggle: () -> Unit) {
    val modifier =
        if (expanded != null) {
            val state = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
            Modifier.heightIn(min = AppDimens.TouchTarget)
                .clickable(
                    role = Role.Button,
                    onClickLabel =
                        stringResource(if (expanded) R.string.collapse else R.string.expand),
                    onClick = onToggle,
                )
                .semantics { stateDescription = state }
        } else {
            Modifier
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { heading() }
                .padding(top = PvotSpacing.M, bottom = PvotSpacing.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        if (expanded != null) {
            Spacer(Modifier.width(PvotSpacing.XS))
            Icon(
                painterResource(
                    if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(AppDimens.IconL),
            )
        }
    }
}

@Composable
private fun TaskRowCard(
    row: TaskRow,
    overdue: Boolean,
    now: Instant,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val task = row.task
    val done = task.completed != null
    val colors = MaterialTheme.colorScheme
    PvotCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier.padding(
                    end = PvotSpacing.L,
                    top = PvotSpacing.XS,
                    bottom = PvotSpacing.XS,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = taskTitle(task.summary)
            val toggleLabel =
                stringResource(if (done) R.string.mark_not_done else R.string.mark_done, title)
            Checkbox(
                checked = done,
                onCheckedChange = { onToggle() },
                modifier =
                    Modifier.padding(PvotSpacing.XS).semantics { contentDescription = toggleLabel },
            )
            Column(modifier = Modifier.weight(1f).padding(vertical = PvotSpacing.S)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (done) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                MetaRow(row, overdue, now)
            }
            Priority.of(task.priority)
                .takeIf { it != Priority.NONE }
                ?.let { priority ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.ic_flag),
                            contentDescription = null,
                            tint = priority.color(),
                            modifier = Modifier.size(AppDimens.IconM),
                        )
                        Text(
                            stringResource(priority.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = priority.color(),
                        )
                    }
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaRow(row: TaskRow, overdue: Boolean, now: Instant) {
    val task = row.task
    val zone = ZoneId.systemDefault()
    val due =
        task.due?.let {
            dueLabel(
                it,
                now.atZone(zone).toLocalDate(),
                zone,
                rememberDueText(),
                LocalConfiguration.current.locales[0],
            )
        }
    if (due == null && row.subtasksTotal == 0 && task.rrule == null && task.alarms.isEmpty()) {
        return
    }
    val tint =
        if (overdue && task.completed == null) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.labelMedium
    FlowRow(
        verticalArrangement = Arrangement.Center,
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        due?.let { Text(it, style = style, color = tint) }
        if (row.subtasksTotal > 0) {
            val progress =
                pluralStringResource(
                    R.plurals.subtask_progress_description,
                    row.subtasksTotal,
                    row.subtasksDone,
                    row.subtasksTotal,
                )
            Text(
                stringResource(R.string.subtask_progress, row.subtasksDone, row.subtasksTotal),
                style = style,
                color = tint,
                modifier = Modifier.semantics { contentDescription = progress },
            )
        }
        if (task.alarms.isNotEmpty())
            Icon(
                painterResource(R.drawable.ic_alarm),
                stringResource(R.string.has_reminders),
                Modifier.size(AppDimens.IconXs),
                tint = tint,
            )
        if (task.rrule != null)
            Icon(
                painterResource(R.drawable.ic_repeat),
                stringResource(R.string.repeats),
                Modifier.size(AppDimens.IconXs),
                tint = tint,
            )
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
        placeholder = stringResource(R.string.quick_reminder),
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
                        contentDescription = stringResource(R.string.add_reminder_item),
                        onClick = submit,
                    )
                }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}

internal val Priority.label: Int
    get() =
        when (this) {
            Priority.NONE -> R.string.priority_none
            Priority.LOW -> R.string.priority_low
            Priority.MEDIUM -> R.string.priority_medium
            Priority.HIGH -> R.string.priority_high
        }

@Composable
internal fun Priority.color(): Color =
    when (this) {
        Priority.HIGH -> MaterialTheme.colorScheme.error
        Priority.MEDIUM -> MaterialTheme.colorScheme.tertiary
        Priority.LOW -> MaterialTheme.colorScheme.primary
        Priority.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

private const val TASK_ROW = "task"
private const val SECTION_HEADER = "header"
