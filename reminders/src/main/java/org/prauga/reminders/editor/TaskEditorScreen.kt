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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSegmentedControl
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarAction
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.prauga.notes.core.model.EntryTime
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.PlainTextField
import org.prauga.notes.core.ui.StateContent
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
        PvotSegmentedControl(
            options = Priority.entries.map { stringResource(it.label) },
            selectedIndex = state.priority.ordinal,
            onSelect = { onEvent(TaskEditorEvent.SetPriority(Priority.entries[it])) },
            modifier = Modifier.fillMaxWidth(),
        )

        Label(stringResource(R.string.subtasks))
        state.subtasks.forEach { subtask ->
            val done = subtask.completed != null
            val title = taskTitle(subtask.summary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = done,
                    onCheckedChange = { onEvent(TaskEditorEvent.SetSubtaskDone(subtask.id, it)) },
                )
                Text(
                    title,
                    style = typography.bodyLarge,
                    color = if (done) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onEvent(TaskEditorEvent.RemoveSubtask(subtask.id)) }) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.remove_subtask, title),
                        Modifier.size(AppDimens.IconM),
                    )
                }
            }
        }
        var newSubtask by rememberSaveable { mutableStateOf("") }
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DueChips(due: EntryTime?, onEvent: (TaskEditorEvent) -> Unit) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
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
    if (pickDate) {
        val initial = dueDate ?: today
        val picker =
            rememberDatePickerState(
                initialSelectedDateMillis =
                    initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let {
                            onEvent(
                                TaskEditorEvent.SetDate(
                                    Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                                )
                            )
                        }
                        pickDate = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickDate = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = picker)
        }
    }
    if (pickTime) {
        val initial = (due as? EntryTime.DateTime)?.dateTime?.toLocalTime() ?: LocalTime.of(9, 0)
        val context = LocalContext.current
        val picker =
            rememberTimePickerState(
                initialHour = initial.hour,
                initialMinute = initial.minute,
                is24Hour = android.text.format.DateFormat.is24HourFormat(context),
            )
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(TaskEditorEvent.SetTime(LocalTime.of(picker.hour, picker.minute)))
                        pickTime = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = picker)
                }
            },
        )
    }
}

@Composable
private fun RepeatChip(rrule: String?, onSelect: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = repeatLabel(rrule, RepeatPreset.of(rrule))
    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(label) },
            leadingIcon = {
                Icon(painterResource(R.drawable.ic_repeat), null, Modifier.size(AppDimens.IconM))
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RepeatPreset.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        onSelect(option.rule)
                        expanded = false
                    },
                )
            }
        }
    }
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
    var expanded by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        alarms.forEach { minutes ->
            val label = alarmLabel(minutes)
            InputChip(
                selected = false,
                onClick = { onEvent(TaskEditorEvent.RemoveAlarm(minutes)) },
                label = { Text(label) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_alarm), null, Modifier.size(AppDimens.IconM))
                },
                trailingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.remove_alarm, label),
                        Modifier.size(AppDimens.IconS),
                    )
                },
            )
        }
        val remaining = ALARM_PRESETS - alarms.toSet()
        if (remaining.isNotEmpty()) {
            Box {
                AssistChip(
                    onClick = { expanded = true },
                    label = { Text(stringResource(R.string.alarm_add)) },
                    leadingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            null,
                            Modifier.size(AppDimens.IconM),
                        )
                    },
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    remaining.forEach { minutes ->
                        DropdownMenuItem(
                            text = { Text(alarmLabel(minutes)) },
                            onClick = {
                                onEvent(TaskEditorEvent.AddAlarm(minutes))
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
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
