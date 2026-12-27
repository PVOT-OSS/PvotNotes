// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

import java.text.BreakIterator
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.prauga.journal.feed.moment
import org.prauga.notes.core.model.Entry

internal data class JournalInsights(
    val wordsThisMonth: Int,
    val entriesThisYear: Int,
    val daysThisYear: Int,
) {
    companion object {
        /** Entries count by the day they are about ([Entry.start], else when they were created). */
        fun from(entries: List<Entry>, today: LocalDate, zone: ZoneId): JournalInsights {
            val month = YearMonth.from(today)
            val dated =
                entries
                    .filter { it.deletedAt == null && !it.archived }
                    .map { it to it.moment(zone).toLocalDate() }
            val thisYear = dated.filter { (_, day) -> day.year == today.year }
            return JournalInsights(
                wordsThisMonth =
                    thisYear
                        .filter { (_, day) -> YearMonth.from(day) == month }
                        .sumOf { (entry, _) ->
                            countWords(entry.summary) + countWords(entry.description)
                        },
                entriesThisYear = thisYear.size,
                daysThisYear = thisYear.map { (_, day) -> day }.distinct().size,
            )
        }

        private val TaskBox = Regex("""(?m)^(\s*(?:[-*+]|\d+[.)])\s+)\[[ xX]]""")

        /** Words as the word breaker splits them, leaving out punctuation and checklist boxes. */
        fun countWords(text: String): Int {
            if (text.isBlank()) return 0
            val plain = text.replace(TaskBox, "$1")
            val words = BreakIterator.getWordInstance().apply { setText(plain) }
            var count = 0
            var start = words.first()
            var end = words.next()
            while (end != BreakIterator.DONE) {
                if ((start until end).any { Character.isLetterOrDigit(plain.codePointAt(it)) }) {
                    count++
                }
                start = end
                end = words.next()
            }
            return count
        }
    }
}
