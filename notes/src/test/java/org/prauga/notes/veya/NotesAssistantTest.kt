// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.veya

import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.prauga.assistant.sdk.Sensitivity
import org.prauga.assistant.sdk.testing.FakeVeya
import org.prauga.assistant.sdk.testing.Said
import org.prauga.notes.core.model.Classification
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry

class NotesAssistantTest {
    private val stored = LinkedHashMap<Long, Entry>()
    private var locked = false

    private val notes =
        object : AssistantNotes {
            override suspend fun find(text: String) =
                stored.values.filter { "${it.summary} ${it.description}".contains(text, true) }

            override suspend fun add(text: String) = put("", text)

            override suspend fun append(id: Long, text: String) {
                val note = stored.getValue(id)
                stored[id] = note.copy(description = note.description + "\n" + text)
            }

            override suspend fun trash(id: Long) {
                stored.remove(id)
            }
        }

    private val words =
        AssistantWords(
            label = "Notes",
            synonyms = listOf("notes"),
            untitled = "Untitled",
            add = "Add a note",
            addExamples = listOf("add a note {text}", "take a note {text}", "add a note"),
            addQuestion = "What?",
            added = "Added.",
            undone = "Deleted.",
            append = "Add to a note",
            appendExamples =
                listOf(
                    "add {text} to my {title} note",
                    "add {text} to the {title} note",
                    "write {text} in my {title} note",
                ),
            appendQuestion = "Which?",
            appended = "Added it.",
            whichNote = "Which note?",
            noSuchNote = "No such note.",
            locked = "Locked.",
        )

    private val assistant = NotesAssistant(notes, words) { locked }
    private val veya = FakeVeya(assistant, assistant)

    private fun put(title: String, text: String, kind: Classification? = null): Long {
        val id = stored.size + 1L
        stored[id] =
            Entry(
                id = id,
                uid = "$id",
                component = Component.VJOURNAL,
                collectionId = 1,
                summary = title,
                description = text,
                classification = kind,
                created = Instant.EPOCH,
                lastModified = Instant.EPOCH,
            )
        return id
    }

    @Test
    fun aNoteIsAddedLinkedAndUndone() = runBlocking {
        val said = veya.say("Take a note Call the Dentist") as Said.Ran
        assertEquals("Call the Dentist", stored.values.single().description)
        assertEquals("pvotnotes://note/1", said.result.link)
        veya.undo(said)
        assertTrue(stored.isEmpty())
        assertTrue(veya.say("add a note") is Said.Missing)
    }

    @Test
    fun severalNotesWithTheTitleAreAskedAbout() = runBlocking {
        put("Trip to Goa", "tickets")
        put("Trip to Delhi", "train")
        val said = veya.say("add sunscreen to my trip note") as Said.Ran
        assertEquals(listOf("Trip to Goa", "Trip to Delhi"), said.result.options.map { it.label })
        veya.pick(said, said.result.options.first())
        assertEquals("tickets\nsunscreen", stored.getValue(1).description)
        assertEquals("train", stored.getValue(2).description)
    }

    @Test
    fun privateNotesAreSensitiveAndUntitledOnesUseTheirFirstLine() = runBlocking {
        put("", "\nWifi password\nhunter2", Classification.PRIVATE)
        val item = veya.ask("wifi").single()
        assertEquals("Wifi password", item.title)
        assertEquals(Sensitivity.SENSITIVE, item.sensitivity)
    }

    @Test
    fun withTheAppLockOnNothingIsSharedButNotesCanBeAdded() = runBlocking {
        put("Trip", "tickets")
        locked = true
        assertTrue(veya.ask().isEmpty())
        val appended = veya.say("add sunscreen to my trip note") as Said.Ran
        assertFalse(appended.result.succeeded)
        assertEquals("tickets", stored.getValue(1).description)
        assertTrue((veya.say("take a note milk") as Said.Ran).result.succeeded)
    }
}
