// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal

import kotlinx.coroutines.flow.first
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
}
