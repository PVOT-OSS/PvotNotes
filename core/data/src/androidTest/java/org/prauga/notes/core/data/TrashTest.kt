// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.prauga.notes.core.model.Component

@RunWith(AndroidJUnit4::class)
class TrashTest {
    private lateinit var database: EntryDatabase
    private lateinit var repository: EntryRepository
    private val clock = MovableClock(Instant.parse("2026-12-25T10:00:00Z"))

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    EntryDatabase::class.java,
                )
                .build()
        repository = EntryRepository(database, clock)
    }

    @After fun tearDown() = database.close()

    @Test
    fun aTrashedNoteLeavesTheListAndComesBackOnRestore() = runTest {
        val id = note("Groceries")
        repository.moveToTrash(id)
        assertTrue(repository.observeEntries(Component.VJOURNAL).first().isEmpty())
        assertEquals(listOf("Groceries"), deleted())

        repository.restore(id)
        assertEquals(
            listOf("Groceries"),
            repository.observeEntries(Component.VJOURNAL).first().map { it.summary },
        )
        assertTrue(deleted().isEmpty())
    }

    @Test
    fun aTrashedNoteKeepsItsChildrenWithIt() = runTest {
        val parentId = note("List")
        val parent = checkNotNull(repository.getEntry(parentId))
        val child =
            repository.save(
                repository
                    .newEntry(Component.VJOURNAL, parent.collectionId)
                    .copy(summary = "Item", parentUid = parent.uid)
            )
        repository.moveToTrash(parentId)
        assertTrue(repository.observeChildren(parent.uid).first().all { it.deletedAt != null })

        repository.restore(parentId)
        assertNull(repository.getEntry(child)?.deletedAt)
    }

    @Test
    fun onlyNotesPastTheirTimeArePurged() = runTest {
        val old = note("Old")
        repository.moveToTrash(old)
        clock.now = clock.now.plus(Duration.ofDays(20))
        val recent = note("Recent")
        repository.moveToTrash(recent)
        clock.now = clock.now.plus(Duration.ofDays(11))

        repository.purgeTrash(Component.VJOURNAL, keepFor = Duration.ofDays(30))

        assertNull(repository.getEntry(old))
        assertEquals(listOf("Recent"), deleted())
    }

    @Test
    fun emptyingTheTrashKeepsLiveNotes() = runTest {
        note("Live")
        repository.moveToTrash(note("Gone"))
        repository.emptyTrash(Component.VJOURNAL)
        assertTrue(deleted().isEmpty())
        assertEquals(
            listOf("Live"),
            repository.observeEntries(Component.VJOURNAL).first().map { it.summary },
        )
    }

    private suspend fun note(title: String): Long {
        val collection = repository.defaultCollection("Notes")
        return repository.save(
            repository.newEntry(Component.VJOURNAL, collection.id).copy(summary = title)
        )
    }

    private suspend fun deleted() =
        repository.observeDeleted(Component.VJOURNAL).first().map { it.summary }

    private class MovableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = now
    }
}
