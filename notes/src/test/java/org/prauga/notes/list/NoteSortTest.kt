// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.list

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry

class NoteSortTest {
    private fun note(
        title: String,
        created: Long,
        modified: Long,
        pinned: Boolean = false,
        archived: Boolean = false,
    ) =
        Entry(
            uid = title,
            component = Component.VJOURNAL,
            collectionId = 1,
            summary = title,
            created = Instant.ofEpochSecond(created),
            lastModified = Instant.ofEpochSecond(modified),
            pinned = pinned,
            archived = archived,
        )

    private val notes =
        listOf(
            note("banana", created = 1, modified = 30),
            note("Apple", created = 3, modified = 10),
            note("cherry", created = 2, modified = 20, pinned = true),
            note("date", created = 4, modified = 40, archived = true),
        )

    @Test
    fun pinnedComeFirstAndArchivedAreLeftOut() {
        assertEquals(
            listOf("cherry", "banana", "Apple"),
            notes.arranged(NoteSort.MODIFIED).map { it.summary },
        )
    }

    @Test
    fun sortsByCreatedOrTitle() {
        assertEquals(
            listOf("cherry", "Apple", "banana"),
            notes.arranged(NoteSort.CREATED).map { it.summary },
        )
        assertEquals(
            listOf("cherry", "Apple", "banana"),
            notes.arranged(NoteSort.TITLE).map { it.summary },
        )
    }
}
