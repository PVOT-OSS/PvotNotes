// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotSectionHeader
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotMenu
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.components.PvotMenuSeparator
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.components.button.PvotFab
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.button.PvotIconButtonDefaults
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.navigation.PvotTopBar
import com.prauga.pvot.designsystem.navigation.rememberPvotTopBarCompact
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.text.NumberFormat
import org.prauga.journal.R
import org.prauga.journal.journals.JournalDialog
import org.prauga.journal.journals.JournalMark
import org.prauga.notes.core.data.CollectionCount
import org.prauga.notes.core.ui.AppDimens
import org.prauga.notes.core.ui.StateContent

@Composable
internal fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenJournal: (Long?) -> Unit,
    onNewEntry: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val listState = rememberLazyListState()
    var creating by rememberSaveable { mutableStateOf(false) }
    PvotScreenScaffold(
        topBar = {
            PvotTopBar(
                title = stringResource(R.string.app_name),
                compact = rememberPvotTopBarCompact(listState),
            ) {
                PvotMenu(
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
        floatingAction = {
            PvotFab(
                icon = painterResource(R.drawable.ic_add),
                onClick = onNewEntry,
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
            onRetry = { onEvent(HomeEvent.Retry) },
        ) { home ->
            HomeContent(home, listState, padding, onOpenJournal, onNewJournal = { creating = true })
        }
    }
    if (creating) {
        JournalDialog(
            current = null,
            canDelete = false,
            onSave = { name, icon, color -> onEvent(HomeEvent.CreateJournal(name, icon, color)) },
            onDelete = {},
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeState,
    listState: LazyListState,
    padding: PaddingValues,
    onOpenJournal: (Long?) -> Unit,
    onNewJournal: () -> Unit,
) {
    val numbers = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0])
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
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.L),
    ) {
        item { InsightsCard(state.insights, numbers) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PvotSectionHeader(
                        title = stringResource(R.string.journals),
                        modifier =
                            Modifier.weight(1f).padding(start = PvotSpacing.XS).semantics {
                                heading()
                            },
                    )
                    PvotIconButton(
                        icon = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.new_journal),
                        onClick = onNewJournal,
                        colors = PvotIconButtonDefaults.plainColors(),
                    )
                }
                JournalList(state, numbers, onOpenJournal)
            }
        }
    }
}

@Composable
private fun InsightsCard(insights: JournalInsights, numbers: NumberFormat) {
    val words = numbers.format(insights.wordsThisMonth)
    val entries = numbers.format(insights.entriesThisYear)
    val days = numbers.format(insights.daysThisYear)
    val description =
        stringResource(
            R.string.insights_description,
            pluralStringResource(R.plurals.words_this_month, insights.wordsThisMonth, words),
            pluralStringResource(R.plurals.entries_this_year, insights.entriesThisYear, entries),
            pluralStringResource(R.plurals.days_this_year, insights.daysThisYear, days),
        )
    PvotCard(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Column(
            Modifier.padding(PvotSpacing.L),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
        ) {
            Text(
                stringResource(R.string.insights),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val stats =
                listOf(
                    words to stringResource(R.string.stat_words),
                    entries to stringResource(R.string.stat_entries),
                    days to stringResource(R.string.stat_days),
                )
            // Three columns break the labels mid-word at large text sizes, so there they stack.
            if (LocalDensity.current.fontScale < LARGE_FONT_SCALE) {
                Row(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.M)) {
                    stats.forEach { (value, label) -> Stat(value, label, Modifier.weight(1f)) }
                }
            } else {
                stats.forEach { (value, label) -> Stat(value, label, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS)) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun JournalList(state: HomeState, numbers: NumberFormat, onOpenJournal: (Long?) -> Unit) {
    val allEntries =
        pluralStringResource(
            R.plurals.entry_count,
            state.allEntries,
            numbers.format(state.allEntries),
        )
    PvotListGroup {
        item {
            PvotListRow(
                title = stringResource(R.string.all_entries),
                supportingText = allEntries,
                leading = {
                    Icon(
                        painterResource(R.drawable.ic_book),
                        null,
                        Modifier.size(AppDimens.IconL),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailing = { Chevron() },
                onClick = { onOpenJournal(null) },
            )
        }
        state.journals.forEach { journal ->
            item { JournalRow(journal, numbers, onClick = { onOpenJournal(journal.id) }) }
        }
    }
}

@Composable
private fun JournalRow(journal: CollectionCount, numbers: NumberFormat, onClick: () -> Unit) {
    PvotListRow(
        title = journal.name,
        supportingText =
            pluralStringResource(
                R.plurals.entry_count,
                journal.count,
                numbers.format(journal.count),
            ),
        leading = { JournalMark(icon = journal.icon, color = journal.color) },
        trailing = { Chevron() },
        onClick = onClick,
    )
}

@Composable
private fun Chevron() {
    Icon(
        painterResource(R.drawable.ic_chevron_right),
        null,
        Modifier.size(AppDimens.IconL),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private const val LARGE_FONT_SCALE = 1.3f
