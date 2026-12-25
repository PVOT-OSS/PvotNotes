// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.transfer

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry

class MarkdownNoteTest {
    private fun note(title: String, body: String, tags: List<String> = emptyList()) =
        Entry(
            uid = "u",
            component = Component.VJOURNAL,
            collectionId = 1,
            summary = title,
            description = body,
            categories = tags,
            created = Instant.EPOCH,
            lastModified = Instant.EPOCH,
        )

    @Test
    fun aNoteSurvivesTheRoundTrip() {
        val markdown = note("Say \"hi\": plan", "- [ ] milk\n- eggs", listOf("home", "to do")).toMarkdown()

        assertEquals(
            MarkdownNote("Say \"hi\": plan", "- [ ] milk\n- eggs", listOf("home", "to do")),
            parseMarkdownNote(markdown, "whatever.md"),
        )
    }

    @Test
    fun readsAHeadingAsTheTitle() {
        assertEquals(
            MarkdownNote("Trip", "Pack light.", emptyList()),
            parseMarkdownNote("\n# Trip\n\nPack light.\n", "x.md"),
        )
    }

    @Test
    fun fallsBackToTheFileName() {
        assertEquals(
            MarkdownNote("ideas", "just text", emptyList()),
            parseMarkdownNote("just text\n", "ideas.md"),
        )
    }

    @Test
    fun makesSafeFileNames() {
        assertEquals("a b c.md", note("a/b:c", "").markdownFileName("Note"))
        assertEquals("Note.md", note("  ", "").markdownFileName("Note"))
    }
}
