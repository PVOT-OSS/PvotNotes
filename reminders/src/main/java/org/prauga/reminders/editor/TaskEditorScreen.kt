// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.editor

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotChoiceSheet
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSegmentedControl
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.button.PvotIconButtonDefaults
import com.prauga.pvot.designsystem.components.picker.PvotDatePickerDialog
import com.prauga.pvot.designsystem.components.picker.PvotTimePickerDialog
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.prauga.notes.core.model.EntryTime
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.PlainTextField
import org.prauga.notes.core.ui.StateContent
import org.prauga.reminders.ALL_DAY_REMINDER_TIME
import org.prauga.reminders.R
import org.prauga.reminders.list.Priority
import org.prauga.reminders.list.dueLabel
import org.prauga.reminders.list.label
import org.prauga.reminders.list.rememberDueText
import org.prauga.reminders.taskTitle
import timber.log.Timber

private val ALARM_PRESETS = listOf(0, 10, 60, 24 * 60)

@Composable
internal fun TaskEditorScreen(
    viewModel: TaskEditorViewModel,
    canNotify: () -> Boolean,
    canScheduleExact: () -> Boolean,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    EditorEffects(viewModel, snackbar, onClose)
    val access = rememberAlarmAccess(canNotify, canScheduleExact)
    val onEdit: (TaskEditorEvent) -> Unit = { event ->
        onEvent(event)
        if (
            event is TaskEditorEvent.AddAlarm ||
                (event is TaskEditorEvent.SetTime && event.time != null)
        ) {
            access.askForNotifications()
        }
    }
    val loaded = (state as? UiState.Success)?.data
    val scroll = rememberScrollState()
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = "", onBack = onClose, compact = true) {
                if (loaded != null) {
                    PvotTopBarAction(
                        icon = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.delete),
                        onClick = { onEvent(TaskEditorEvent.Delete) },
                    )
                }
            }
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.open_error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(TaskEditorEvent.Retry) },
            notFoundMessage = stringResource(R.string.task_deleted),
        ) { current ->
            EditorContent(
                state = current,
                onEvent = onEdit,
                access = access,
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
private fun EditorEffects(
    viewModel: TaskEditorViewModel,
    snackbar: SnackbarHostState,
    onClose: () -> Unit,
) {
    val resources = LocalResources.current
    val undo = stringResource(R.string.undo)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TaskEditorEffect.Closed -> onClose()
                is TaskEditorEffect.SubtaskRemoved -> {
                    val title =
                        taskTitle(
                            effect.subtask.summary,
                            resources.getString(R.string.untitled_reminder),
                        )
                    val result =
                        snackbar.showSnackbar(
                            resources.getString(R.string.subtask_removed, title),
                            actionLabel = undo,
                            duration = SnackbarDuration.Short,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onEvent(TaskEditorEvent.RestoreSubtask(effect.subtask))
                    }
                }
                is TaskEditorEffect.DateRemoved -> {
                    val result =
                        snackbar.showSnackbar(
                            resources.getString(R.string.date_removed),
                            actionLabel = undo,
                            duration = SnackbarDuration.Short,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onEvent(
                            TaskEditorEvent.RestoreDate(effect.due, effect.rrule, effect.alarms)
                        )
                    }
                }
            }
        }
    }
}

private class AlarmAccess(
    val notificationsOn: Boolean,
    val exactOn: Boolean,
    val askForNotifications: () -> Unit,
)

@Composable
private fun rememberAlarmAccess(
    canNotify: () -> Boolean,
    canScheduleExact: () -> Boolean,
): AlarmAccess {
    var notificationsOn by remember { mutableStateOf(canNotify()) }
    var exactOn by remember { mutableStateOf(canScheduleExact()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val request =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            notificationsOn = canNotify()
        }
    LifecycleResumeEffect(Unit) {
        notificationsOn = canNotify()
        exactOn = canScheduleExact()
        onPauseOrDispose {}
    }
    return AlarmAccess(notificationsOn, exactOn) {
        if (!notificationsOn && !asked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            asked = true
            request.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorContent(
    state: TaskEditorState,
    onEvent: (TaskEditorEvent) -> Unit,
    access: AlarmAccess,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (state.focusTitle) titleFocus.requestFocus() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        PlainTextField(
            value = state.title,
            onValueChange = { onEvent(TaskEditorEvent.SetTitle(it.replace("\n", ""))) },
            placeholder = stringResource(R.string.title),
            style = typography.headlineSmall.copy(color = colors.onSurface),
            imeAction = ImeAction.Next,
            modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
        )
        if (
            state.title.isBlank() && (state.saved || state.notes.isNotBlank() || state.due != null)
        ) {
            Text(
                stringResource(R.string.title_needed),
                style = typography.bodyMedium,
                color = colors.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        PlainTextField(
            value = state.notes,
            onValueChange = { onEvent(TaskEditorEvent.SetNotes(it)) },
            placeholder = stringResource(R.string.notes),
            style = typography.bodyLarge.copy(color = colors.onSurface),
            modifier = Modifier.fillMaxWidth().padding(bottom = PvotSpacing.S),
        )

        Label(stringResource(R.string.due))
        DueChips(state.due, onEvent)

        if (state.due != null) {
            Label(stringResource(R.string.repeat))
            RepeatChip(state.rrule) { onEvent(TaskEditorEvent.SetRepeat(it)) }
        }

        Label(stringResource(R.string.reminders))
        if (state.due == null) {
            Text(
                stringResource(R.string.alarm_needs_date),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        } else {
            AlarmChips(state.alarms, onEvent)
            if (state.alarms.isNotEmpty()) PermissionPrompts(access)
        }

        Label(stringResource(R.string.priority))
        PriorityChoice(state.priority) { onEvent(TaskEditorEvent.SetPriority(it)) }

        Label(stringResource(R.string.subtasks))
        state.subtasks.forEach { subtask ->
            val done = subtask.completed != null
            val title = taskTitle(subtask.summary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier =
                        Modifier.weight(1f)
                            .toggleable(
                                value = done,
                                role = Role.Checkbox,
                                onValueChange = {
                                    onEvent(TaskEditorEvent.SetSubtaskDone(subtask.id, it))
                                },
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(
                        title,
                        style = typography.bodyLarge,
                        color = if (done) colors.onSurfaceVariant else colors.onSurface,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        modifier = Modifier.padding(start = PvotSpacing.S),
                    )
                }
                PvotIconButton(
                    icon = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.remove_subtask, title),
                    onClick = { onEvent(TaskEditorEvent.RemoveSubtask(subtask.id)) },
                    iconSize = AppDimens.IconM,
                    colors = PvotIconButtonDefaults.plainColors(),
                )
            }
        }
        var newSubtask by rememberSaveable { mutableStateOf("") }
        if (state.title.isBlank()) {
            Text(
                stringResource(R.string.subtasks_need_title),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(vertical = PvotSpacing.S),
            )
        } else
            PlainTextField(
                value = newSubtask,
                onValueChange = { newSubtask = it },
                placeholder = stringResource(R.string.add_subtask),
                style = typography.bodyLarge.copy(color = colors.primary),
                singleLine = true,
                imeAction = ImeAction.Done,
                onImeAction = {
                    onEvent(TaskEditorEvent.AddSubtask(newSubtask))
                    newSubtask = ""
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = PvotSpacing.S),
            )

        state.lastModified?.let {
            val now = System.currentTimeMillis()
            Spacer(Modifier.height(PvotSpacing.XS))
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
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = PvotSpacing.M),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DueChips(due: EntryTime?, onEvent: (TaskEditorEvent) -> Unit) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickTime by rememberSaveable { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val locale = LocalConfiguration.current.locales[0]
    val dueDate =
        when (due) {
            is EntryTime.Date -> due.date
            is EntryTime.DateTime -> due.dateTime.toLocalDate()
            null -> null
        }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        if (dueDate == null) {
            AssistChip(
                onClick = { onEvent(TaskEditorEvent.SetDate(today)) },
                label = { Text(stringResource(R.string.today)) },
            )
            AssistChip(
                onClick = { onEvent(TaskEditorEvent.SetDate(today.plusDays(1))) },
                label = { Text(stringResource(R.string.tomorrow)) },
            )
            AssistChip(
                onClick = { pickDate = true },
                label = { Text(stringResource(R.string.pick_date)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_event), null, Modifier.size(AppDimens.IconM))
                },
            )
        } else {
            InputChip(
                selected = true,
                onClick = { pickDate = true },
                label = {
                    Text(dueLabel(EntryTime.Date(dueDate), today, zone, rememberDueText(), locale))
                },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_event), null, Modifier.size(AppDimens.IconM))
                },
            )
            if (due is EntryTime.DateTime) {
                InputChip(
                    selected = true,
                    onClick = { pickTime = true },
                    label = {
                        Text(
                            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                                .withLocale(locale)
                                .format(due.dateTime.toLocalTime())
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_schedule),
                            null,
                            Modifier.size(AppDimens.IconM),
                        )
                    },
                )
                AssistChip(
                    onClick = { onEvent(TaskEditorEvent.SetTime(null)) },
                    label = { Text(stringResource(R.string.remove_time)) },
                )
            } else {
                AssistChip(
                    onClick = { pickTime = true },
                    label = { Text(stringResource(R.string.add_time)) },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_schedule),
                            null,
                            Modifier.size(AppDimens.IconM),
                        )
                    },
                )
            }
            AssistChip(
                onClick = { onEvent(TaskEditorEvent.SetDate(null)) },
                label = { Text(stringResource(R.string.remove_date)) },
            )
        }
    }
    PvotDatePickerDialog(
        visible = pickDate,
        initial = dueDate ?: today,
        onDismiss = { pickDate = false },
        onConfirm = {
            pickDate = false
            onEvent(TaskEditorEvent.SetDate(it))
        },
        title = stringResource(R.string.pick_date),
        today = today,
    )
    PvotTimePickerDialog(
        visible = pickTime,
        initial = (due as? EntryTime.DateTime)?.dateTime?.toLocalTime() ?: ALL_DAY_REMINDER_TIME,
        onDismiss = { pickTime = false },
        onConfirm = {
            pickTime = false
            onEvent(TaskEditorEvent.SetTime(it))
        },
        title = stringResource(R.string.pick_time),
    )
}

@Composable
private fun RepeatChip(rrule: String?, onSelect: (String?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val preset = RepeatPreset.of(rrule)
    val label = repeatLabel(rrule, preset)
    AssistChip(
        onClick = { choosing = true },
        label = { Text(label) },
        leadingIcon = {
            Icon(painterResource(R.drawable.ic_repeat), null, Modifier.size(AppDimens.IconM))
        },
    )
    val presets = RepeatPreset.entries
    val entries =
        presets.map { stringResource(it.label) } + listOfNotNull(label.takeIf { preset == null })
    PvotChoiceSheet(
        visible = choosing,
        title = stringResource(R.string.repeat),
        entries = entries,
        selected = preset?.ordinal ?: presets.size,
        onDismiss = { choosing = false },
        onSelect = { index ->
            choosing = false
            presets.getOrNull(index)?.let { onSelect(it.rule) }
        },
    )
}

@Composable
private fun alarmLabel(minutes: Int): String =
    when {
        minutes == 0 -> stringResource(R.string.alarm_at_due)
        minutes % (24 * 60) == 0 ->
            pluralStringResource(
                R.plurals.alarm_days_before,
                minutes / (24 * 60),
                minutes / (24 * 60),
            )
        minutes % 60 == 0 ->
            pluralStringResource(R.plurals.alarm_hours_before, minutes / 60, minutes / 60)
        else -> pluralStringResource(R.plurals.alarm_minutes_before, minutes, minutes)
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmChips(alarms: List<Int>, onEvent: (TaskEditorEvent) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        alarms.forEach { minutes ->
            AlarmPill(alarmLabel(minutes)) { onEvent(TaskEditorEvent.RemoveAlarm(minutes)) }
        }
        val remaining = ALARM_PRESETS - alarms.toSet()
        if (remaining.isNotEmpty()) {
            AssistChip(
                onClick = { adding = true },
                label = { Text(stringResource(R.string.alarm_add)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(AppDimens.IconM))
                },
            )
            PvotChoiceSheet(
                visible = adding,
                title = stringResource(R.string.alarm_add),
                entries = remaining.map { alarmLabel(it) },
                selected = -1,
                onDismiss = { adding = false },
                onSelect = { index ->
                    adding = false
                    onEvent(TaskEditorEvent.AddAlarm(remaining[index]))
                },
            )
        }
    }
}

@Composable
private fun AlarmPill(label: String, onRemove: () -> Unit) {
    Row(
        modifier =
            Modifier.border(
                    AppDimens.Hairline,
                    MaterialTheme.colorScheme.outlineVariant,
                    MaterialTheme.shapes.small,
                )
                .padding(start = PvotSpacing.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_alarm), null, Modifier.size(AppDimens.IconM))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = PvotSpacing.S),
        )
        PvotIconButton(
            icon = painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.remove_alarm, label),
            onClick = onRemove,
            iconSize = AppDimens.IconS,
            colors = PvotIconButtonDefaults.plainColors(),
        )
    }
}

@Composable
private fun PermissionPrompts(access: AlarmAccess) {
    val context = LocalContext.current
    if (!access.notificationsOn) {
        AccessCard(
            title = stringResource(R.string.notifications_off_title),
            message = stringResource(R.string.notifications_off),
            action = stringResource(R.string.open_settings),
        ) {
            context.openSettings(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }
    if (!access.exactOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        AccessCard(
            title = stringResource(R.string.exact_alarm_title),
            message = stringResource(R.string.exact_alarm_message),
            action = stringResource(R.string.exact_alarm_allow),
        ) {
            context.openSettings(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    "package:${context.packageName}".toUri(),
                )
            )
        }
    }
}

@Composable
private fun AccessCard(title: String, message: String, action: String, onAction: () -> Unit) {
    PvotCard(modifier = Modifier.fillMaxWidth().padding(top = PvotSpacing.XS)) {
        Column(
            Modifier.padding(PvotSpacing.L),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PvotButton(
                text = action,
                onClick = onAction,
                style = PvotButtonStyle.Tonal,
                modifier = Modifier.padding(top = PvotSpacing.S),
            )
        }
    }
}

// Some OEM builds have no screen for these settings; the app's details page always exists.
private fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "No settings screen for %s", intent.action)
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
        )
    }
}

// Four segments squeeze their labels at large text sizes, so there they wrap as chips instead.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PriorityChoice(selected: Priority, onSelect: (Priority) -> Unit) {
    if (LocalDensity.current.fontScale < LARGE_FONT_SCALE) {
        PvotSegmentedControl(
            options = Priority.entries.map { stringResource(it.label) },
            selectedIndex = selected.ordinal,
            onSelect = { onSelect(Priority.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        modifier = Modifier.selectableGroup(),
    ) {
        Priority.entries.forEach { priority ->
            FilterChip(
                selected = priority == selected,
                onClick = { onSelect(priority) },
                label = { Text(stringResource(priority.label)) },
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}

private const val LARGE_FONT_SCALE = 1.3f
