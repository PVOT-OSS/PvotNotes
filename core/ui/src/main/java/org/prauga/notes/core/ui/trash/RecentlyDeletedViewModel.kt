// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.trash

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry
import timber.log.Timber

/**
 * Recently deleted entries of [component]. [onRestored] runs after an entry comes back, and
 * [beforeDeleteForever] before entries are deleted for good, for what the app keeps beside the
 * database, such as alarms or photo files.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecentlyDeletedViewModel(
    private val repository: EntryRepository,
    private val component: Component,
    private val onRestored: suspend (Entry) -> Unit = {},
    private val beforeDeleteForever: suspend (List<Entry>) -> Unit = {},
) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val restoredEntries = Channel<Long>(Channel.BUFFERED)
    val restored: Flow<Long> = restoredEntries.receiveAsFlow()

    val state: StateFlow<UiState<List<Entry>>> =
        attempt
            .flatMapLatest {
                repository
                    .observeDeleted(component)
                    .map<List<Entry>, UiState<List<Entry>>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.message.orEmpty(), it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: RecentlyDeletedEvent) {
        when (event) {
            is RecentlyDeletedEvent.Restore -> restore(event.id)
            is RecentlyDeletedEvent.DeleteForever ->
                deleteForever(deleted().filter { it.id == event.id })
            RecentlyDeletedEvent.Empty -> deleteForever(deleted())
            RecentlyDeletedEvent.Retry -> attempt.update { it + 1 }
        }
    }

    private fun deleted(): List<Entry> = (state.value as? UiState.Success)?.data.orEmpty()

    private fun restore(id: Long) {
        viewModelScope.launch {
            try {
                repository.restore(id)
                repository.getEntry(id)?.let { onRestored(it) }
                restoredEntries.send(id)
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't restore entry %d", id)
            }
        }
    }

    private fun deleteForever(entries: List<Entry>) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            try {
                beforeDeleteForever(entries)
                entries.forEach { repository.delete(it.id) }
            } catch (e: SQLiteException) {
                Timber.e(e, "Couldn't delete %d entries", entries.size)
            }
        }
    }
}
