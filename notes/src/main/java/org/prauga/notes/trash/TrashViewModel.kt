// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.trash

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

@OptIn(ExperimentalCoroutinesApi::class)
internal class TrashViewModel(private val repository: EntryRepository) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val restoredNotes = Channel<Long>(Channel.BUFFERED)
    val restored: Flow<Long> = restoredNotes.receiveAsFlow()

    val state: StateFlow<UiState<List<Entry>>> =
        attempt
            .flatMapLatest {
                repository
                    .observeDeleted(Component.VJOURNAL)
                    .map<List<Entry>, UiState<List<Entry>>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.message.orEmpty(), it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: TrashEvent) {
        when (event) {
            is TrashEvent.Restore ->
                viewModelScope.launch {
                    repository.restore(event.id)
                    restoredNotes.send(event.id)
                }
            is TrashEvent.DeleteForever -> viewModelScope.launch { repository.delete(event.id) }
            TrashEvent.Empty ->
                viewModelScope.launch { repository.emptyTrash(Component.VJOURNAL) }
            TrashEvent.Retry -> attempt.update { it + 1 }
        }
    }
}
