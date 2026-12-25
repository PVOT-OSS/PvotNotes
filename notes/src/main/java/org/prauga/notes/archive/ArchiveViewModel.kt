// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry

@OptIn(ExperimentalCoroutinesApi::class)
internal class ArchiveViewModel(private val repository: EntryRepository) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<UiState<List<Entry>>> =
        attempt
            .flatMapLatest {
                repository
                    .observeEntries(Component.VJOURNAL)
                    .map<List<Entry>, UiState<List<Entry>>> { notes ->
                        UiState.Success(
                            notes.filter { it.archived }.sortedByDescending { it.lastModified }
                        )
                    }
                    .catch { emit(UiState.Error(it.message.orEmpty(), it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: ArchiveEvent) {
        when (event) {
            is ArchiveEvent.Unarchive ->
                viewModelScope.launch { repository.setArchived(event.id, false) }
            ArchiveEvent.Retry -> attempt.update { it + 1 }
        }
    }
}
