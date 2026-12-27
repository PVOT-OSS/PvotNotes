// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.veya

import org.prauga.assistant.sdk.ActionOption
import org.prauga.assistant.sdk.ActionProvider
import org.prauga.assistant.sdk.ActionRequest
import org.prauga.assistant.sdk.ActionResult
import org.prauga.assistant.sdk.ActionSlot
import org.prauga.assistant.sdk.AssistantAction
import org.prauga.assistant.sdk.ContextItem
import org.prauga.assistant.sdk.ContextProvider
import org.prauga.assistant.sdk.ContextQuery
import org.prauga.assistant.sdk.ContextType
import org.prauga.assistant.sdk.Sensitivity
import org.prauga.notes.core.model.Classification
import org.prauga.notes.core.model.Entry

/**
 * What Notes offers the Veya assistant: finding notes, writing one and adding to one. With the app
 * lock on it shares nothing and only takes new notes, since Veya would show what the lock hides.
 */
internal class NotesAssistant(
    private val notes: AssistantNotes,
    private val words: AssistantWords,
    private val lockOn: suspend () -> Boolean,
) : ContextProvider, ActionProvider {
    override val types = listOf(ContextType(NOTE, words.label, words.synonyms))

    override val maxSensitivity = Sensitivity.SENSITIVE

    override val actions =
        listOf(
            AssistantAction(
                ADD,
                words.add,
                words.add,
                listOf(ActionSlot(TEXT, question = words.addQuestion)),
                words.addExamples,
            ),
            AssistantAction(
                APPEND,
                words.append,
                words.append,
                listOf(
                    ActionSlot(TEXT, question = words.addQuestion),
                    ActionSlot(TITLE, question = words.appendQuestion),
                ),
                words.appendExamples,
            ),
        )

    override suspend fun query(query: ContextQuery): List<ContextItem> {
        if (lockOn()) return emptyList()
        return notes
            .find(query.text.orEmpty())
            .asSequence()
            .filterNot { it.archived }
            .filter { note -> query.since?.let { note.lastModified.toEpochMilli() >= it } != false }
            .take(query.limit)
            .map { it.toItem() }
            .toList()
    }

    override suspend fun perform(request: ActionRequest): ActionResult {
        val text = request[TEXT]?.trim().orEmpty()
        if (text.isEmpty()) return ActionResult.failed(words.addQuestion)
        return when (request.actionId) {
            ADD -> {
                val id = notes.add(text)
                ActionResult.done(words.added, link(id), undo = id.toString())
            }
            APPEND -> append(text, request)
            else -> ActionResult.failed("")
        }
    }

    override suspend fun undo(token: String): ActionResult {
        val id = token.toLongOrNull() ?: return ActionResult.failed("")
        notes.trash(id)
        return ActionResult.done(words.undone)
    }

    private suspend fun append(text: String, request: ActionRequest): ActionResult {
        if (lockOn()) return ActionResult.failed(words.locked)
        val title = request[TITLE].orEmpty()
        val picked = request[PICKED]?.toLongOrNull()
        val titled = notes.find(title).filter { it.title().contains(title, ignoreCase = true) }
        val exact = titled.filter { it.title().equals(title, ignoreCase = true) }
        val found =
            if (picked != null) titled.filter { it.id == picked } else exact.ifEmpty { titled }
        if (found.isEmpty()) return ActionResult.failed(words.noSuchNote)
        if (found.size > 1) {
            val options =
                found.take(MOST_OPTIONS).map {
                    ActionOption(it.title().take(SHOWN), mapOf(PICKED to it.id.toString()))
                }
            return ActionResult.choose(words.whichNote, options)
        }
        val note = found.single()
        notes.append(note.id, text)
        return ActionResult.done(words.appended, link(note.id))
    }

    private fun Entry.toItem() =
        ContextItem(
            id = id.toString(),
            type = NOTE,
            title = title(),
            timestamp = lastModified.toEpochMilli(),
            sensitivity =
                when (classification) {
                    Classification.PRIVATE,
                    Classification.CONFIDENTIAL -> Sensitivity.SENSITIVE
                    Classification.PUBLIC,
                    null -> Sensitivity.PERSONAL
                },
            content = if (summary.isBlank()) "" else description,
            link = link(id),
        )

    private fun Entry.title(): String =
        summary.ifBlank { description.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }
            .trim()
            .ifEmpty { words.untitled }

    companion object {
        const val SCHEME = "pvotnotes"
        private const val NOTE = "note"
        private const val ADD = "note.add"
        private const val APPEND = "note.append"
        private const val TEXT = "text"
        private const val TITLE = "title"
        private const val PICKED = "picked"
        private const val MOST_OPTIONS = 6
        private const val SHOWN = 60

        fun link(id: Long) = "$SCHEME://note/$id"
    }
}

/** The notes the assistant may reach. */
internal interface AssistantNotes {
    /** Notes that match [text], newest first; all of them when it is empty. */
    suspend fun find(text: String): List<Entry>

    suspend fun add(text: String): Long

    suspend fun append(id: Long, text: String)

    suspend fun trash(id: Long)
}

/** What people say for notes, and what Notes answers, in the phone's language. */
internal class AssistantWords(
    val label: String,
    val synonyms: List<String>,
    val untitled: String,
    val add: String,
    val addExamples: List<String>,
    val addQuestion: String,
    val added: String,
    val undone: String,
    val append: String,
    val appendExamples: List<String>,
    val appendQuestion: String,
    val appended: String,
    val whichNote: String,
    val noSuchNote: String,
    val locked: String,
)
