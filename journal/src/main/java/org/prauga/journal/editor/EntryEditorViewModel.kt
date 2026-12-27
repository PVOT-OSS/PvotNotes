// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.editor

import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.prauga.journal.AttachmentStore
import org.prauga.journal.EntryEditor
import org.prauga.journal.Journals
import org.prauga.journal.feed.moment
import org.prauga.journal.notice.EntryNotices
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.Attachment
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.model.EntryNotFoundException
import org.prauga.notes.core.model.EntryTime
import org.prauga.notes.core.ui.markdown.MarkdownParser
import timber.log.Timber

@OptIn(FlowPreview::class)
internal class EntryEditorViewModel(
    private val repository: EntryRepository,
    private val store: AttachmentStore,
    private val key: EntryEditor,
    private val journals: Journals,
    private val applicationScope: CoroutineScope,
    private val notices: EntryNotices,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val form = MutableStateFlow<EntryEditorState?>(null)
    private val loadFailure = MutableStateFlow<Throwable?>(null)
    val state: StateFlow<UiState<EntryEditorState>> =
        combine(form, loadFailure, repository.observeCollections()) { current, failure, journals ->
                when {
                    current != null -> UiState.Success(current.copy(journals = journals))
                    failure != null -> UiState.Error(failure.message.orEmpty(), failure)
                    else -> UiState.Loading
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private val effectChannel = Channel<EntryEditorEffect>(Channel.BUFFERED)
    val effects: Flow<EntryEditorEffect> = effectChannel.receiveAsFlow()

    private val edits = Channel<Unit>(Channel.CONFLATED)
    private val saveLock = Mutex()
    private var entry: Entry? = null
    private var deleted = false
    private var revised = false
    private val removedPhotos = mutableListOf<Attachment>()

    init {
        load()
        viewModelScope.launch { edits.receiveAsFlow().debounce(SAVE_DELAY_MS).collect { save() } }
    }

    private fun load() {
        loadFailure.value = null
        viewModelScope.launch {
            val loaded =
                try {
                    open()
                } catch (e: SQLiteException) {
                    Timber.e(e, "Couldn't open entry %d", key.id)
                    loadFailure.value = e
                    return@launch
                }
            if (loaded == null) {
                loadFailure.value = EntryNotFoundException(key.id)
                return@launch
            }
            entry = loaded
            form.value =
                EntryEditorState(
                    moment = loaded.moment(ZoneId.systemDefault()),
                    title = loaded.summary,
                    body = loaded.description,
                    categories = loaded.categories,
                    attachments = loaded.attachments,
                    journalId = loaded.collectionId,
                    lastModified = loaded.lastModified.takeIf { loaded.id != 0L },
                    saved = loaded.id != 0L,
                    editing = loaded.id == 0L,
                    focusBody = loaded.id == 0L,
                )
            if (loaded.id == 0L && !loaded.isBlank()) edits.send(Unit)
        }
    }

    /** The entry to edit: the stored one, a new one, or null when the stored one is gone. */
    private suspend fun open(): Entry? {
        val id = savedId(key)
        if (id != null) return repository.getEntry(id)?.takeIf { it.deletedAt == null }
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone).withSecond(0).withNano(0)
        val day = key.date?.let(::dateOrNull)
        val start = if (day == null || day == now.toLocalDate()) now else day.atTime(12, 0)
        val shared = key.image?.let { store.import(it.toUri()) }
        if (key.image != null && shared == null)
            effectChannel.send(EntryEditorEffect.PhotosNotAdded(1))
        return repository
            .newEntry(Component.VJOURNAL, journals.target(key.journalId))
            .copy(
                summary = key.title,
                description = key.text,
                start = EntryTime.DateTime(start, zone),
                attachments = listOfNotNull(shared),
            )
    }

    fun onEvent(event: EntryEditorEvent) {
        when (event) {
            is EntryEditorEvent.SetTitle -> edit { it.copy(title = event.title) }
            is EntryEditorEvent.SetBody -> edit { it.copy(body = event.body) }
            is EntryEditorEvent.ToggleTask ->
                edit { it.copy(body = MarkdownParser.toggleTask(it.body, event.line)) }
            is EntryEditorEvent.SetDate ->
                edit { it.copy(moment = event.date.atTime(it.moment.toLocalTime())) }
            is EntryEditorEvent.SetTime ->
                edit { it.copy(moment = it.moment.toLocalDate().atTime(event.time)) }
            is EntryEditorEvent.SetEditing ->
                form.update { it?.copy(editing = event.editing, focusBody = event.editing) }
            is EntryEditorEvent.SetJournal -> setJournal(event.id)
            is EntryEditorEvent.AddCategory -> addCategory(event.category)
            is EntryEditorEvent.RemoveCategory ->
                edit { it.copy(categories = it.categories - event.category) }
            is EntryEditorEvent.AddPhotos -> addPhotos(event.uris)
            is EntryEditorEvent.RemovePhoto -> removePhoto(event.attachment)
            is EntryEditorEvent.RestorePhoto -> restorePhoto(event.attachment, event.index)
            EntryEditorEvent.Delete -> delete()
            EntryEditorEvent.Retry -> if (form.value == null) load()
        }
    }

    private fun setJournal(id: Long) {
        if (form.value?.journalId == id) return
        edit { it.copy(journalId = id) }
        viewModelScope.launch { journals.remember(id) }
    }

    private fun addCategory(category: String) {
        val name = category.trim().removePrefix("#").trim()
        if (name.isEmpty()) return
        edit { state ->
            if (name in state.categories) state
            else state.copy(categories = state.categories + name)
        }
    }

    private fun addPhotos(uris: List<Uri>) {
        if (form.value == null) return
        form.update { it?.copy(importing = it.importing + uris.size) }
        viewModelScope.launch {
            val imported = uris.mapNotNull { store.import(it) }
            form.update { it?.copy(importing = it.importing - uris.size) }
            edit { it.copy(attachments = it.attachments + imported) }
            val failed = uris.size - imported.size
            if (failed > 0) effectChannel.send(EntryEditorEffect.PhotosNotAdded(failed))
        }
    }

    // The file stays until the editor closes, so Undo can put the photo back.
    private fun removePhoto(attachment: Attachment) {
        val index = form.value?.attachments?.indexOf(attachment) ?: return
        if (index < 0) return
        removedPhotos += attachment
        edit { it.copy(attachments = it.attachments - attachment) }
        effectChannel.trySend(EntryEditorEffect.PhotoRemoved(attachment, index))
    }

    private fun restorePhoto(attachment: Attachment, index: Int) {
        if (!removedPhotos.remove(attachment)) return
        edit { state ->
            val photos = state.attachments.toMutableList()
            photos.add(index.coerceAtMost(photos.size), attachment)
            state.copy(attachments = photos)
        }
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
                    notices.postTrashed(id)
                }
            }
        }
        effectChannel.trySend(EntryEditorEffect.Closed)
    }

    override fun onCleared() {
        val removed = removedPhotos.toList()
        applicationScope.launch {
            if (!deleted) save()
            store.delete(removed)
        }
    }

    private fun edit(transform: (EntryEditorState) -> EntryEditorState) {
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

    /** Stores [state] over [base] when it changed; the entry's id, or 0 when there is none. */
    private suspend fun persist(base: Entry, state: EntryEditorState): Long {
        val updated = base.updatedWith(state)
        if (updated.id == 0L && updated.isBlank()) return 0L
        if (updated.id != 0L && updated == base) return updated.id
        val id = repository.save(updated, newRevision = !revised)
        if (updated.id == 0L) journals.remember(updated.collectionId)
        revised = true
        return id
    }

    private fun Entry.updatedWith(state: EntryEditorState) =
        copy(
            summary = state.title.trim(),
            description = state.body,
            categories = state.categories,
            attachments = state.attachments,
            collectionId = state.journalId,
            start = EntryTime.DateTime(state.moment, ZoneId.systemDefault()),
        )

    private fun dateOrNull(iso: String): LocalDate? =
        try {
            LocalDate.parse(iso)
        } catch (_: DateTimeParseException) {
            null
        }

    private fun savedId(key: EntryEditor): Long? =
        key.id.takeIf { it != 0L } ?: savedStateHandle.get<Long>(KEY_ID)

    private fun Entry.isBlank() =
        summary.isBlank() && description.isBlank() && categories.isEmpty() && attachments.isEmpty()

    private companion object {
        const val SAVE_DELAY_MS = 500L
        const val KEY_ID = "id"
    }
}
