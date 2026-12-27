// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.notes.core.model.Component
import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.model.EntryTime

class JournalInsightsTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 27)

    private fun entry(
        at: LocalDateTime?,
        summary: String = "",
        description: String = "",
        created: Instant = Instant.EPOCH,
        zone: ZoneId? = this.zone,
    ) =
        Entry(
            uid = "u",
            component = Component.VJOURNAL,
            collectionId = 1,
            summary = summary,
            description = description,
            start = at?.let { EntryTime.DateTime(it, zone) },
            created = created,
            lastModified = created,
        )

    @Test
    fun countsWordsInTitleAndTextOfThisMonthOnly() {
        val insights =
            JournalInsights.from(
                listOf(
                    entry(LocalDateTime.of(2026, 12, 1, 0, 0), "Morning walk", "Cold and *bright*"),
                    entry(LocalDateTime.of(2026, 12, 31, 23, 59), description = "- [x] pack bags"),
                    entry(LocalDateTime.of(2026, 11, 30, 23, 59), description = "not counted"),
                    entry(LocalDateTime.of(2025, 12, 10, 9, 0), description = "last year"),
                ),
                today,
                zone,
            )
        assertEquals(7, insights.wordsThisMonth)
    }

    @Test
    fun countsEntriesAndDistinctDaysOfThisYear() {
        val insights =
            JournalInsights.from(
                listOf(
                    entry(LocalDateTime.of(2026, 1, 1, 0, 0)),
                    entry(LocalDateTime.of(2026, 1, 1, 22, 0)),
                    entry(LocalDateTime.of(2026, 6, 15, 12, 0)),
                    entry(LocalDateTime.of(2025, 12, 31, 23, 59)),
                    entry(LocalDateTime.of(2027, 1, 1, 0, 0)),
                ),
                today,
                zone,
            )
        assertEquals(3, insights.entriesThisYear)
        assertEquals(2, insights.daysThisYear)
    }

    @Test
    fun datesEntriesInTheGivenZone() {
        val utc = ZoneId.of("UTC")
        val insights =
            JournalInsights.from(
                listOf(entry(LocalDateTime.of(2025, 12, 31, 20, 0), "Late", zone = utc)),
                today,
                zone,
            )
        assertEquals(1, insights.entriesThisYear)
    }

    @Test
    fun fallsBackToCreatedWithoutAStart() {
        val created = LocalDateTime.of(2026, 12, 2, 10, 0).atZone(zone).toInstant()
        val insights =
            JournalInsights.from(listOf(entry(null, "Two words", created = created)), today, zone)
        assertEquals(1, insights.entriesThisYear)
        assertEquals(2, insights.wordsThisMonth)
    }

    @Test
    fun leavesOutDeletedAndArchivedEntries() {
        val at = LocalDateTime.of(2026, 12, 2, 10, 0)
        val insights =
            JournalInsights.from(
                listOf(
                    entry(at, "Gone").copy(deletedAt = Instant.EPOCH),
                    entry(at, "Shelved").copy(archived = true),
                ),
                today,
                zone,
            )
        assertEquals(JournalInsights(0, 0, 0), insights)
    }

    @Test
    fun countsNoWordsInBlankOrPunctuationOnlyText() {
        assertEquals(0, JournalInsights.countWords(""))
        assertEquals(0, JournalInsights.countWords("  \n\t "))
        assertEquals(0, JournalInsights.countWords("## --- > * ` [ ]"))
    }

    @Test
    fun countsWordsBeyondAscii() {
        assertEquals(3, JournalInsights.countWords("Café crème brûlée"))
        assertEquals(2, JournalInsights.countWords("Привет, мир!"))
        assertEquals(2, JournalInsights.countWords("**it's** 42 🎉"))
    }
}
