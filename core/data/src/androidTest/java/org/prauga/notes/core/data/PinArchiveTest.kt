// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.prauga.notes.core.model.Component

@RunWith(AndroidJUnit4::class)
class PinArchiveTest {
    private lateinit var database: EntryDatabase
    private lateinit var repository: EntryRepository

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    EntryDatabase::class.java,
                )
                .build()
        val clock = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC)
        repository = EntryRepository(database, clock)
    }

    @After fun tearDown() = database.close()

    @Test
    fun pinningAndArchivingKeepTheRevision() = runTest {
        val id = note("Plan")
        val before = checkNotNull(repository.getEntry(id))

        repository.setPinned(id, true)
        repository.setArchived(id, true)

        val after = checkNotNull(repository.getEntry(id))
        assertTrue(after.pinned)
        assertTrue(after.archived)
        assertEquals(before.sequence, after.sequence)
        assertEquals(before.lastModified, after.lastModified)
    }

    @Test
    fun savingAnEditKeepsThePin() = runTest {
        val id = note("Plan")
        repository.setPinned(id, true)

        repository.save(checkNotNull(repository.getEntry(id)).copy(summary = "Plan B"))

        val saved = checkNotNull(repository.getEntry(id))
        assertEquals("Plan B", saved.summary)
        assertTrue(saved.pinned)
        assertFalse(saved.archived)
    }

    private suspend fun note(title: String): Long {
        val collection = repository.defaultCollection("Notes")
        return repository.save(
            repository.newEntry(Component.VJOURNAL, collection.id).copy(summary = title)
        )
    }
}
