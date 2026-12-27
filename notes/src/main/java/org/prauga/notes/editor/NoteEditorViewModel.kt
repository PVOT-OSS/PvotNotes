// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.editor

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.prauga.notes.NoteEditor
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.model.EntryCollection
import org.prauga.notes.core.model.EntryNotFoundException
import org.prauga.notes.core.ui.markdown.MarkdownParser
import org.prauga.notes.notice.NoteNotice
import org.prauga.notes.notice.NoteNotices
import timber.log.Timber

@OptIn(FlowPreview::class)
internal class NoteEditorViewModel(
    private val repository: EntryRepository,
    private val key: NoteEditor,
    private val defaultCollectionName: String,
    private val applicationScope: CoroutineScope,
    private val notices: NoteNotices,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val form = MutableStateFlow<NoteEditorState?>(null)
    private val loadFailure = MutableStateFlow<Throwable?>(null)
    val state: StateFlow<UiState<NoteEditorState>> =
        combine(form, loadFailure) { current, failure ->
                when {
                    current != null -> UiState.Success(current)
                    failure != null -> UiState.Error(failure.message.orEmpty(), failure)
                    else -> UiState.Loading
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private val closed = Channel<NoteEditorEffect>(Channel.BUFFERED)
    val effects: Flow<NoteEditorEffect> = closed.receiveAsFlow()

    private val edits = Channel<Unit>(Channel.CONFLATED)
    private val saveLock = Mutex()
    private var entry: Entry? = null
    private var collections: List<EntryCollection> = emptyList()
    private var deleted = false
    private var revised = false

    init {
        load()
        viewModelScope.launch {
            repository.observeCollections().collect { list ->
                collections = list
                form.update { it?.copy(collections = list) }
            }
        }
        viewModelScope.launch { edits.receiveAsFlow().debounce(SAVE_DELAY_MS).collect { save() } }
    }

    private fun load() {
        loadFailure.value = null
        viewModelScope.launch {
            val loaded =
                try {
                    open()
                } catch (e: SQLiteException) {
                    Timber.e(e, "Couldn't open note %d", key.id)
                    loadFailure.value = e
                    return@launch
                }
            if (loaded == null) {
                loadFailure.value = EntryNotFoundException(key.id)
                return@launch
            }
            entry = loaded
            form.value =
                NoteEditorState(
                    title = loaded.summary,
                    body = loaded.description,
                    categories = loaded.categories,
                    color = loaded.color,
                    collectionId = loaded.collectionId,
                    collections = collections,
                    lastModified = loaded.lastModified.takeIf { loaded.id != 0L },
                    saved = loaded.id != 0L,
                    focusTitle = loaded.id == 0L && loaded.isBlank(),
                    editing = loaded.id == 0L,
                    pinned = loaded.pinned,
                    archived = loaded.archived,
                )
            if (loaded.id == 0L && !loaded.isBlank()) edits.send(Unit)
        }
    }

    /** The note to edit: the stored one, a new one, or null when the stored one is gone. */
    private suspend fun open(): Entry? {
        val id = savedId(key)
        if (id != null) return repository.getEntry(id)?.takeIf { it.deletedAt == null }
        return repository
            .newEntry(
                Component.VJOURNAL,
                initialCollection(key.collectionId, defaultCollectionName),
            )
            .copy(summary = key.title, description = key.text)
    }

    private fun setTitle(title: String) = edit { it.copy(title = title) }

    private fun setBody(body: String) = edit { it.copy(body = body) }

    private fun addCategory(category: String) {
        val name = category.trim().removePrefix("#").trim()
        if (name.isEmpty()) return
        edit { state ->
            if (state.categories.contains(name)) state
            else state.copy(categories = state.categories + name)
        }
    }

    private fun toggleTask(line: Int) = edit {
        it.copy(body = MarkdownParser.toggleTask(it.body, line))
    }

    private fun setEditing(editing: Boolean) {
        if (form.value == null) return
        form.update { it?.copy(editing = editing, focusTitle = false) }
    }

    private fun setCollection(id: Long) = edit { it.copy(collectionId = id) }

    private fun setColor(color: Int?) = edit { it.copy(color = color) }

    private fun removeCategory(category: String) = edit {
        it.copy(categories = it.categories - category)
    }

    private fun delete() {
        if (deleted) return
        deleted = true
        val base = entry
        val state = form.value
        applicationScope.launch {
            saveLock.withLock {
                val id = if (base != null && state != null) persist(base, state) else 0L
                if (id != 0L) {
                    repository.moveToTrash(id)
                    notices.post(NoteNotice.Trashed(id))
                }
            }
        }
        closed.trySend(NoteEditorEffect.Closed)
    }

    // Archiving leaves the note, like deleting does; the list shows it again once unarchived.
    private fun setArchived(archived: Boolean) {
        edit { it.copy(archived = archived, pinned = it.pinned && !archived) }
        if (!archived) return
        applicationScope.launch {
            save()
            entry?.id?.takeIf { it != 0L }?.let { notices.post(NoteNotice.Archived(it)) }
        }
        closed.trySend(NoteEditorEffect.Closed)
    }

    fun onEvent(event: NoteEditorEvent) {
        when (event) {
            is NoteEditorEvent.SetTitle -> setTitle(event.title)
            is NoteEditorEvent.SetBody -> setBody(event.body)
            is NoteEditorEvent.AddCategory -> addCategory(event.category)
            is NoteEditorEvent.RemoveCategory -> removeCategory(event.category)
            is NoteEditorEvent.ToggleTask -> toggleTask(event.line)
            is NoteEditorEvent.SetEditing -> setEditing(event.editing)
            is NoteEditorEvent.SetCollection -> setCollection(event.collectionId)
            is NoteEditorEvent.SetColor -> setColor(event.color)
            NoteEditorEvent.TogglePin -> edit { it.copy(pinned = !it.pinned) }
            is NoteEditorEvent.SetArchived -> setArchived(event.archived)
            NoteEditorEvent.Delete -> delete()
            NoteEditorEvent.Retry -> if (form.value == null) load()
        }
    }

    override fun onCleared() {
        if (!deleted) applicationScope.launch { save() }
    }

    private fun edit(transform: (NoteEditorState) -> NoteEditorState) {
        if (form.value == null) return
        form.update { it?.let(transform) }
        edits.trySend(Unit)
    }

    private suspend fun save() =
        saveLock.withLock {
            val base = entry ?: return@withLock
            if (deleted) return@withLock
            val state = form.value ?: return@withLock
            val id = persist(base, state)
            if (id == 0L) return@withLock
            savedStateHandle[KEY_ID] = id
            val stored = repository.getEntry(id) ?: return@withLock
            entry = stored
            form.update { it?.copy(lastModified = stored.lastModified, saved = true) }
        }

    private suspend fun persist(base: Entry, state: NoteEditorState): Long {
        val updated = base.updatedWith(state)
        if (updated.id == 0L && updated.isBlank()) return 0L
        val flagsOnly = updated == base.copy(pinned = updated.pinned, archived = updated.archived)
        if (updated.id != 0L && flagsOnly) {
            if (updated.pinned != base.pinned) repository.setPinned(updated.id, updated.pinned)
            if (updated.archived != base.archived)
                repository.setArchived(updated.id, updated.archived)
            return updated.id
        }
        val id = repository.save(updated, newRevision = !revised)
        revised = true
        return id
    }

    private fun Entry.updatedWith(state: NoteEditorState) =
        copy(
            summary = state.title.trim(),
            description = state.body,
            categories = state.categories,
            color = state.color,
            collectionId = state.collectionId,
            pinned = state.pinned,
            archived = state.archived,
        )

    private suspend fun initialCollection(requested: Long, defaultName: String): Long {
        val all = repository.observeCollections().first()
        return all.firstOrNull { it.id == requested }?.id
            ?: repository.defaultCollection(defaultName).id
    }

    private fun savedId(key: NoteEditor): Long? =
        key.id.takeIf { it != 0L } ?: savedStateHandle.get<Long>(KEY_ID)

    private fun Entry.isBlank() = summary.isBlank() && description.isBlank() && categories.isEmpty()

    private companion object {
        const val SAVE_DELAY_MS = 500L
        const val KEY_ID = "id"
    }
}
