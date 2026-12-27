// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.veya

import android.content.Context
import com.prauga.pvot.applock.PvotAppLock
import kotlinx.coroutines.flow.first
import org.prauga.assistant.sdk.AssistantSDK
import org.prauga.notes.AppContainer
import org.prauga.notes.R
import org.prauga.notes.core.data.EntryFilter
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry

/** Offers the notes to Veya; it gets nothing until the user turns Notes on there. */
internal fun offerToVeya(context: Context, container: AppContainer) {
    val lock = PvotAppLock.get(context)
    val assistant =
        NotesAssistant(StoredNotes(container), words(context)) {
            lock.state.first { it.loaded }.enabled
        }
    AssistantSDK.registerContextProvider(assistant)
    AssistantSDK.registerActionProvider(assistant)
}

private class StoredNotes(private val container: AppContainer) : AssistantNotes {
    private val repository
        get() = container.repository

    override suspend fun find(text: String): List<Entry> =
        repository.observeEntries(Component.VJOURNAL, EntryFilter(query = text)).first()

    override suspend fun add(text: String): Long {
        val collection = repository.defaultCollection(container.defaultCollectionName)
        val note = repository.newEntry(Component.VJOURNAL, collection.id)
        return repository.save(note.copy(description = text))
    }

    override suspend fun append(id: Long, text: String) {
        val note = repository.getEntry(id) ?: return
        val body = if (note.description.isBlank()) text else note.description.trimEnd() + "\n" + text
        repository.save(note.copy(description = body))
    }

    override suspend fun trash(id: Long) = repository.moveToTrash(id)
}

private fun words(context: Context): AssistantWords {
    fun list(id: Int) = context.resources.getStringArray(id).toList()
    return AssistantWords(
        label = context.getString(R.string.app_name),
        synonyms = list(R.array.veya_note_words),
        untitled = context.getString(R.string.untitled_note),
        add = context.getString(R.string.veya_add),
        addExamples = list(R.array.veya_add_examples),
        addQuestion = context.getString(R.string.veya_add_question),
        added = context.getString(R.string.veya_added),
        undone = context.getString(R.string.veya_undone),
        append = context.getString(R.string.veya_append),
        appendExamples = list(R.array.veya_append_examples),
        appendQuestion = context.getString(R.string.veya_append_question),
        appended = context.getString(R.string.veya_appended),
        whichNote = context.getString(R.string.veya_which_note),
        noSuchNote = context.getString(R.string.veya_no_such_note),
        locked = context.getString(R.string.veya_locked),
    )
}
