// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.journal.Journals
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModel(
    private val repository: EntryRepository,
    private val journals: Journals,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<UiState<HomeState>> =
        attempt
            .flatMapLatest {
                home()
                    .map<HomeState, UiState<HomeState>> { UiState.Success(it) }
                    .catch {
                        Timber.e(it, "Couldn't load the journals")
                        emit(UiState.Error(it.message.orEmpty(), it))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.Retry -> attempt.update { it + 1 }
            is HomeEvent.CreateJournal -> createJournal(event)
        }
    }

    private fun createJournal(event: HomeEvent.CreateJournal) {
        if (event.name.isBlank()) return
        viewModelScope.launch {
            try {
                journals.save(0, event.name, event.icon, event.color)
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't create a journal")
            }
        }
    }

    // The first journal is created up front so Home lists it before anything is written.
    private fun home() = flow {
        journals.default()
        emitAll(
            combine(
                repository.observeEntries(Component.VJOURNAL),
                repository.observeCollectionCounts(Component.VJOURNAL),
            ) { entries, counts ->
                val zone = ZoneId.systemDefault()
                HomeState(
                    insights = JournalInsights.from(entries, LocalDate.now(zone), zone),
                    journals = counts,
                )
            }
        )
    }
}
