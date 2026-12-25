// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.collections

import android.net.Uri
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.EntryCollection
import org.prauga.notes.transfer.NotesTransfer

@OptIn(ExperimentalCoroutinesApi::class)
internal class CollectionsViewModel(
    private val repository: EntryRepository,
    private val transfer: NotesTransfer,
    private val defaultCollectionName: String,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val messageChannel = Channel<CollectionsMessage>(Channel.BUFFERED)
    val messages: Flow<CollectionsMessage> = messageChannel.receiveAsFlow()

    val state: StateFlow<UiState<CollectionsState>> =
        attempt
            .flatMapLatest {
                combine(
                        repository.observeCollectionCounts(Component.VJOURNAL),
                        repository.observeDeleted(Component.VJOURNAL),
                        repository.observeEntries(Component.VJOURNAL),
                    ) { collections, deleted, notes ->
                        CollectionsState(collections, deleted.size, notes.count { it.archived })
                    }
                    .map<CollectionsState, UiState<CollectionsState>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(it.message.orEmpty(), it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun onEvent(event: CollectionsEvent) {
        when (event) {
            is CollectionsEvent.Save -> save(event.id, event.name, event.color)
            is CollectionsEvent.Delete -> delete(event.id)
            is CollectionsEvent.Export -> export(event.folder)
            is CollectionsEvent.Import -> import(event.files)
            CollectionsEvent.Retry -> attempt.update { it + 1 }
        }
    }

    private fun save(id: Long, name: String, color: Int?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveCollection(EntryCollection(id = id, name = trimmed, color = color))
        }
    }

    private fun delete(id: Long) {
        val collections = (state.value as? UiState.Success)?.data?.collections ?: return
        if (collections.size <= 1) return
        viewModelScope.launch { repository.deleteCollection(id) }
    }

    private fun export(folder: Uri) {
        viewModelScope.launch {
            val written = transfer.export(folder)
            messageChannel.send(
                written?.let { CollectionsMessage.Exported(it) } ?: CollectionsMessage.ExportFailed
            )
        }
    }

    private fun import(files: List<Uri>) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val collection = repository.defaultCollection(defaultCollectionName).id
            messageChannel.send(CollectionsMessage.Imported(transfer.import(files, collection)))
        }
    }
}
