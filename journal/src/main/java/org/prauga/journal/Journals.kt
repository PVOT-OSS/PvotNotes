// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

import kotlinx.coroutines.flow.first
import org.prauga.journal.journals.firstGrapheme
import org.prauga.notes.core.data.EntryRepository
import org.prauga.notes.core.model.EntryCollection

internal class Journals(
    private val repository: EntryRepository,
    private val preferences: JournalPreferences,
    private val defaultName: String,
) {
    /** The oldest journal, created with the default name when there is none yet. */
    suspend fun default(): EntryCollection = repository.defaultCollection(defaultName)

    /** [preferred] while it exists, else the journal last written to, else the default one. */
    suspend fun target(preferred: Long? = null): Long {
        val ids = repository.observeCollections().first().map { it.id }
        return preferred?.takeIf { it in ids }
            ?: preferences.lastJournal()?.takeIf { it in ids }
            ?: default().id
    }

    suspend fun remember(id: Long) = preferences.setLastJournal(id)

    suspend fun save(id: Long, name: String, icon: String?, color: Int?): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "A journal needs a name" }
        return repository.saveCollection(
            EntryCollection(
                id = id,
                name = trimmed,
                color = color,
                icon = icon?.let(::firstGrapheme)?.ifEmpty { null },
            )
        )
    }

    /** Moves the journal's entries to Recently deleted, then removes it; the only one stays. */
    suspend fun delete(id: Long) {
        val moveTo = repository.observeCollections().first().firstOrNull { it.id != id } ?: return
        repository.deleteCollection(id, moveEntriesTo = moveTo.id)
    }
}
