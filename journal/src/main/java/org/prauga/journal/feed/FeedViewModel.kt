// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.feed

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.prauga.journal.JournalPreferences
import org.prauga.journal.Journals
import org.prauga.journal.notice.EntryNotices
import org.prauga.notes.core.data.EntryFilter
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.EntryTime
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
internal class FeedViewModel(
    private val repository: EntryRepository,
    private val preferences: JournalPreferences,
    private val journals: Journals,
    private val journalId: Long?,
    private val notices: EntryNotices,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val trashed: StateFlow<Long?> = notices.trashed

    private val addedEntries = Channel<QuickEntry>(Channel.BUFFERED)
    val added: Flow<QuickEntry> = addedEntries.receiveAsFlow()

    private val closedChannel = Channel<Unit>(Channel.CONFLATED)
    val closed: Flow<Unit> = closedChannel.receiveAsFlow()

    private val controls = MutableStateFlow<FeedControls?>(null)
    private val attempt = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            val grouping = preferences.grouping()
            val week = savedStateHandle.get<String>(KEY_WEEK)?.let(LocalDate::parse)
            val day = savedStateHandle.get<String>(KEY_DAY)?.let(LocalDate::parse)
            controls.update { it ?: FeedControls(grouping, week ?: LocalDate.now(), day) }
        }
    }

    val state: StateFlow<UiState<FeedState>> =
        attempt
            .flatMapLatest {
                feed()
                    .map<FeedState, UiState<FeedState>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.message.orEmpty(), it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: FeedEvent) {
        when (event) {
            is FeedEvent.SetGrouping -> {
                controls.update { it?.copy(grouping = event.grouping) }
                viewModelScope.launch { preferences.setGrouping(event.grouping) }
            }
            is FeedEvent.ShiftWeek -> setControls { it.copy(week = it.week.plusWeeks(event.weeks)) }
            is FeedEvent.SelectDay ->
                setControls {
                    it.copy(
                        selectedDay = if (it.selectedDay == event.day) null else event.day,
                        week = event.day,
                    )
                }
            FeedEvent.ClearDay -> setControls { it.copy(selectedDay = null) }
            is FeedEvent.QuickAdd -> quickAdd(event.text)
            FeedEvent.Retry -> attempt.update { it + 1 }
            is FeedEvent.TrashNoticeShown -> notices.handled(event.id)
            is FeedEvent.UndoTrash -> viewModelScope.launch { restore(event.id) }
            is FeedEvent.SaveJournal -> saveJournal(event)
            FeedEvent.DeleteJournal -> deleteJournal()
        }
    }

    private fun saveJournal(event: FeedEvent.SaveJournal) {
        val id = journalId ?: return
        if (event.name.isBlank()) return
        viewModelScope.launch {
            try {
                journals.save(id, event.name, event.icon, event.color)
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't save journal %d", id)
            }
        }
    }

    private fun deleteJournal() {
        val id = journalId ?: return
        viewModelScope.launch {
            try {
                journals.delete(id)
                closedChannel.send(Unit)
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't delete journal %d", id)
            }
        }
    }

    private fun setControls(transform: (FeedControls) -> FeedControls) {
        val updated = controls.updateAndGet { it?.let(transform) } ?: return
        savedStateHandle[KEY_WEEK] = updated.week.toString()
        savedStateHandle[KEY_DAY] = updated.selectedDay?.toString()
    }

    private suspend fun restore(id: Long) {
        try {
            repository.restore(id)
        } catch (e: SQLiteException) {
            Timber.e(e, "Couldn't restore entry %d", id)
        }
    }

    private fun feed() =
        combine(
            repository.observeEntries(Component.VJOURNAL, EntryFilter(collectionId = journalId)),
            repository.observeCollectionCounts(Component.VJOURNAL),
            controls.filterNotNull(),
        ) { entries, journals, controls ->
            val zone = ZoneId.systemDefault()
            val days = entries.map { it.moment(zone).toLocalDate() }.toSet()
            val shown =
                controls.selectedDay?.let { day ->
                    entries.filter { it.moment(zone).toLocalDate() == day }
                } ?: entries
            FeedState(
                controls = controls,
                entries = shown,
                daysWithEntries = days,
                journal = journals.firstOrNull { it.id == journalId },
                journalCount = journals.size,
            )
        }

    // A quick entry is for now, or for noon on the selected day when looking at another day.
    private fun quickAdd(text: String) {
        val body = text.trim()
        if (body.isEmpty()) return
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            val day = controls.value?.selectedDay?.takeIf { it != now.toLocalDate() }
            val start =
                EntryTime.DateTime(
                    day?.atTime(12, 0) ?: now.toLocalDateTime().withSecond(0).withNano(0),
                    zone,
                )
            try {
                val journal = journals.target(journalId)
                val id =
                    repository.save(
                        repository
                            .newEntry(Component.VJOURNAL, journal)
                            .copy(description = body, start = start)
                    )
                journals.remember(journal)
                addedEntries.send(QuickEntry(id, day))
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't save a quick entry")
            }
        }
    }

    private companion object {
        const val KEY_WEEK = "week"
        const val KEY_DAY = "day"
    }
}
