// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.feed

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.PvotSegmentedControl
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.components.button.PvotFab
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.button.PvotIconButtonDefaults
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.PvotTopBarMenu
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.filterNotNull
import org.prauga.journal.AttachmentImage
import org.prauga.journal.R
import org.prauga.journal.journals.DeleteJournalDialog
import org.prauga.journal.journals.JournalDialog
import org.prauga.notes.core.model.Attachment
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.StateContent
import org.prauga.notes.core.ui.markdown.MarkdownText

@Composable
internal fun FeedScreen(
    viewModel: FeedViewModel,
    fileOf: (Attachment) -> File?,
    onOpenEntry: (Long) -> Unit,
    onNewEntry: (LocalDate?) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val snackbar = remember { SnackbarHostState() }
    val trashedMessage = stringResource(R.string.entry_moved_to_trash)
    val undo = stringResource(R.string.undo)
    LaunchedEffect(viewModel) {
        viewModel.trashed.filterNotNull().collect { id ->
            onEvent(FeedEvent.TrashNoticeShown(id))
            val result =
                snackbar.showSnackbar(
                    trashedMessage,
                    actionLabel = undo,
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) onEvent(FeedEvent.UndoTrash(id))
        }
    }
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    LaunchedEffect(viewModel) {
        viewModel.added.collect { added ->
            val message =
                added.day?.let {
                    resources.getString(
                        R.string.entry_added_on,
                        bestFormatter("EEEEdMMMM", locale).format(it),
                    )
                } ?: resources.getString(R.string.entry_added)
            val result =
                snackbar.showSnackbar(
                    message,
                    actionLabel = resources.getString(R.string.open),
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) onOpenEntry(added.id)
        }
    }
    LaunchedEffect(viewModel) { viewModel.closed.collect { onBack() } }
    val loaded = (state as? UiState.Success)?.data
    val listState = rememberLazyListState()
    val compact = rememberPvotTopBarCompact(listState)
    var editingJournal by rememberSaveable { mutableStateOf(false) }
    var deletingJournal by rememberSaveable { mutableStateOf(false) }
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(title = feedTitle(loaded), onBack = onBack, compact = compact) {
                if (loaded?.journal != null) {
                    PvotTopBarMenu(
                        entries =
                            listOf(
                                PvotMenuItem(
                                    label = stringResource(R.string.edit_journal),
                                    onClick = { editingJournal = true },
                                    icon = R.drawable.ic_edit,
                                )
                            ),
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
            }
        },
        snackbarHost = { PvotSnackbarHost(snackbar) },
        floatingAction = {
            PvotFab(
                icon = painterResource(R.drawable.ic_add),
                onClick = { onNewEntry(loaded?.controls?.selectedDay) },
                contentDescription = stringResource(R.string.new_entry),
                text = stringResource(R.string.new_entry),
            )
        },
    ) { padding ->
        StateContent(
            state = state,
            padding = padding,
            errorTitle = stringResource(R.string.error_title),
            errorMessage = stringResource(R.string.error_message),
            onRetry = { onEvent(FeedEvent.Retry) },
        ) { current ->
            FeedContent(current, listState, padding, onEvent, fileOf, onOpenEntry)
        }
    }
    val journal = loaded?.journal ?: return
    if (editingJournal) {
        JournalDialog(
            current = journal,
            canDelete = loaded.journalCount > 1,
            onSave = { name, icon, color -> onEvent(FeedEvent.SaveJournal(name, icon, color)) },
            onDelete = { deletingJournal = true },
            onDismiss = { editingJournal = false },
        )
    }
    if (deletingJournal) {
        DeleteJournalDialog(
            journal = journal,
            onDelete = { onEvent(FeedEvent.DeleteJournal) },
            onDismiss = { deletingJournal = false },
        )
    }
}

@Composable
private fun FeedContent(
    state: FeedState,
    listState: LazyListState,
    padding: PaddingValues,
    onEvent: (FeedEvent) -> Unit,
    fileOf: (Attachment) -> File?,
    onOpenEntry: (Long) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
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
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
    ) {
        item {
            WeekStrip(
                week = state.controls.week,
                selected = state.controls.selectedDay,
                daysWithEntries = state.daysWithEntries,
                locale = locale,
                onShift = { onEvent(FeedEvent.ShiftWeek(it)) },
                onSelect = { onEvent(FeedEvent.SelectDay(it)) },
                onClear = { onEvent(FeedEvent.ClearDay) },
            )
        }
        item { QuickAdd(onAdd = { onEvent(FeedEvent.QuickAdd(it)) }) }
        if (state.controls.selectedDay == null) {
            item {
                PvotSegmentedControl(
                    options = Grouping.entries.map { stringResource(it.label) },
                    selectedIndex = state.controls.grouping.ordinal,
                    onSelect = { onEvent(FeedEvent.SetGrouping(Grouping.entries[it])) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (state.entries.isEmpty()) {
            item {
                if (state.controls.selectedDay != null) {
                    PvotEmptyContent(
                        message = stringResource(R.string.no_entries_on_day),
                        actionLabel = stringResource(R.string.show_all_days),
                        onAction = { onEvent(FeedEvent.ClearDay) },
                        modifier = Modifier.fillMaxWidth().padding(top = AppDimens.EmptyStateTop),
                    )
                } else {
                    PvotEmptyContent(
                        message = stringResource(R.string.no_entries),
                        modifier = Modifier.fillMaxWidth().padding(top = AppDimens.EmptyStateTop),
                    )
                }
            }
        }
        val grouping =
            if (state.controls.selectedDay != null) Grouping.DAY else state.controls.grouping
        timeline(state.entries, grouping, zone, locale).forEach { (period, entries) ->
            item(key = "period-${period.grouping}-${period.start}") {
                Text(
                    periodTitle(period, LocalDate.now(zone), locale),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = PvotSpacing.S),
                )
            }
            items(entries, key = { it.id }) { entry ->
                Box(Modifier.animateItem()) {
                    EntryCard(
                        entry,
                        fileOf,
                        grouping,
                        zone,
                        locale,
                        onClick = { onOpenEntry(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun feedTitle(state: FeedState?): String =
    when {
        state == null -> ""
        state.journal != null -> state.journal.name
        else -> stringResource(R.string.all_entries)
    }

private val Grouping.label: Int
    get() =
        when (this) {
            Grouping.DAY -> R.string.group_day
            Grouping.WEEK -> R.string.group_week
            Grouping.MONTH -> R.string.group_month
        }

@Composable
private fun periodTitle(period: Period, today: LocalDate, locale: Locale): String =
    when (period.grouping) {
        Grouping.DAY ->
            when (period.start) {
                today -> stringResource(R.string.today)
                today.minusDays(1) -> stringResource(R.string.yesterday)
                else ->
                    bestFormatter(
                            if (period.start.year == today.year) "EEEEdMMMM" else "EEEEdMMMMy",
                            locale,
                        )
                        .format(period.start)
            }
        Grouping.WEEK ->
            stringResource(R.string.week_of, bestFormatter("dMMMMy", locale).format(period.start))
        Grouping.MONTH -> bestFormatter("MMMMy", locale).format(period.start)
    }

@Composable
private fun WeekStrip(
    week: LocalDate,
    selected: LocalDate?,
    daysWithEntries: Set<LocalDate>,
    locale: Locale,
    onShift: (Long) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
) {
    val days = weekDays(week, locale)
    Column(verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
        ) {
            Text(
                monthLabel(days.first(), days.last(), locale),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (selected != null) {
                PvotButton(
                    text = stringResource(R.string.show_all_days),
                    onClick = onClear,
                    style = PvotButtonStyle.Text,
                )
            }
            PvotIconButton(
                icon = painterResource(R.drawable.ic_chevron_left),
                contentDescription = stringResource(R.string.previous_week),
                onClick = { onShift(-1) },
                colors = PvotIconButtonDefaults.plainColors(),
            )
            PvotIconButton(
                icon = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.next_week),
                onClick = { onShift(1) },
                colors = PvotIconButtonDefaults.plainColors(),
            )
        }
        // Seven 48dp days don't fit inside the list's gutters on a 360dp phone.
        Row(Modifier.bleed(PvotSpacing.L - PvotSpacing.S)) {
            days.forEach { day ->
                DayCell(
                    day = day,
                    selected = day == selected,
                    today = day == LocalDate.now(),
                    hasEntries = day in daysWithEntries,
                    locale = locale,
                    onClick = { onSelect(day) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    selected: Boolean,
    today: Boolean,
    hasEntries: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(day)
    val label =
        when {
            today && hasEntries -> stringResource(R.string.day_today_with_entries, date)
            today -> stringResource(R.string.day_today, date)
            hasEntries -> stringResource(R.string.day_with_entries, date)
            else -> date
        }
    val shape = RoundedCornerShape(AppDimens.CardCorner)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .defaultMinSize(minHeight = AppDimens.TouchTarget)
                .clip(shape)
                .background(if (selected) colors.primary else Color.Transparent)
                .then(
                    if (today && !selected)
                        Modifier.border(AppDimens.Hairline, colors.primary, shape)
                    else Modifier
                )
                .clickable(
                    onClickLabel =
                        stringResource(if (selected) R.string.show_all_days else R.string.show_day),
                    role = Role.Tab,
                    onClick = onClick,
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    this.selected = selected
                }
                .padding(vertical = PvotSpacing.S),
    ) {
        val content = if (selected) colors.onPrimary else colors.onSurface
        Text(
            DateTimeFormatter.ofPattern("EEEEE", locale).format(day),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) content else colors.onSurfaceVariant,
        )
        Text(
            DateTimeFormatter.ofPattern("d", locale).format(day),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (today) FontWeight.Bold else null,
            color = content,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(PvotSpacing.XS))
        Box(
            Modifier.size(AppDimens.Dot)
                .background(
                    if (hasEntries) (if (selected) colors.onPrimary else colors.primary)
                    else Color.Transparent,
                    CircleShape,
                )
        )
    }
}

@Composable
private fun monthLabel(first: LocalDate, last: LocalDate, locale: Locale): String {
    if (YearMonth.from(first) == YearMonth.from(last)) {
        return bestFormatter("MMMMy", locale).format(first)
    }
    val format = bestFormatter("MMMy", locale)
    return stringResource(R.string.month_range, format.format(first), format.format(last))
}

/** A formatter with [skeleton]'s fields in the order and style [locale] writes them. */
private fun bestFormatter(skeleton: String, locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

/** Lays the content out [horizontal] wider on each side than the space it is given. */
private fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx()
    val placeable =
        measurable.measure(
            constraints.copy(
                minWidth = constraints.maxWidth + 2 * extra,
                maxWidth = constraints.maxWidth + 2 * extra,
            )
        )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

@Composable
private fun EntryCard(
    entry: Entry,
    fileOf: (Attachment) -> File?,
    grouping: Grouping,
    zone: ZoneId,
    locale: Locale,
    onClick: () -> Unit,
) {
    val moment = entry.moment(zone)
    val stamp =
        if (grouping == Grouping.DAY) {
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(moment)
        } else {
            stringResource(
                R.string.date_and_time,
                bestFormatter("EEEdMMM", locale).format(moment),
                DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                    .withLocale(locale)
                    .format(moment),
            )
        }
    PvotCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(PvotSpacing.L),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            Text(
                stamp,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (entry.summary.isNotBlank()) {
                Text(
                    entry.summary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry.description.isNotBlank()) {
                MarkdownText(
                    markdown = entry.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxBlocks = 4,
                )
            }
            if (entry.attachments.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
                    entry.attachments.take(3).forEachIndexed { index, attachment ->
                        AttachmentImage(
                            file = fileOf(attachment),
                            contentDescription =
                                stringResource(
                                    R.string.photo_of,
                                    index + 1,
                                    entry.attachments.size,
                                ),
                            maxPx = 320,
                            modifier =
                                Modifier.size(AppDimens.Thumbnail)
                                    .clip(RoundedCornerShape(AppDimens.CardCorner)),
                        )
                    }
                    if (entry.attachments.size > 3) {
                        val more = entry.attachments.size - 3
                        val moreDescription =
                            pluralStringResource(R.plurals.more_photos_description, more, more)
                        Text(
                            stringResource(R.string.more_photos, more),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier =
                                Modifier.align(Alignment.CenterVertically)
                                    .padding(start = PvotSpacing.XS)
                                    .semantics { contentDescription = moreDescription },
                        )
                    }
                }
            }
            if (entry.categories.isNotEmpty()) {
                Text(
                    entry.categories.map { stringResource(R.string.tag, it) }.joinToString("  "),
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
        placeholder = stringResource(R.string.quick_entry),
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
                        contentDescription = stringResource(R.string.add_entry),
                        onClick = submit,
                    )
                }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}
