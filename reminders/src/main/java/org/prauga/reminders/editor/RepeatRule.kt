// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.editor

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

internal enum class Frequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

/**
 * The parts of an iCalendar RRULE that can be put into words; [parse] returns null for any rule
 * with parts beyond these, such as BYMONTHDAY or a numbered BYDAY.
 */
internal data class RepeatRule(
    val frequency: Frequency,
    val interval: Int = 1,
    val days: List<DayOfWeek> = emptyList(),
    val count: Int? = null,
    val until: LocalDate? = null,
) {
    companion object {
        fun parse(rrule: String): RepeatRule? {
            val parts =
                rrule
                    .removePrefix("RRULE:")
                    .split(';')
                    .filter { it.isNotBlank() }
                    .map { part ->
                        val (name, value) =
                            part.split('=', limit = 2).takeIf { it.size == 2 } ?: return null
                        name.trim().uppercase() to value.trim().uppercase()
                    }
                    .toMap()
            val frequency =
                parts["FREQ"]?.let { name -> Frequency.entries.firstOrNull { it.name == name } }
                    ?: return null
            if (parts.keys.any { it !in KNOWN_PARTS }) return null
            val interval = parts["INTERVAL"]?.let { it.toIntOrNull() ?: return null } ?: 1
            val days =
                parts["BYDAY"]
                    ?.split(',')
                    ?.map { DAYS[it] ?: return null }
                    ?.distinct()
                    ?.sorted()
                    .orEmpty()
            if (days.isNotEmpty() && frequency != Frequency.WEEKLY) return null
            val count = parts["COUNT"]?.let { it.toIntOrNull() ?: return null }
            val until = parts["UNTIL"]?.let { untilDate(it) ?: return null }
            if (interval < 1 || (count != null && count < 1)) return null
            return RepeatRule(frequency, interval, days, count, until)
        }

        private fun untilDate(value: String): LocalDate? =
            try {
                LocalDate.parse(value.take(UNTIL_DATE_LENGTH), DateTimeFormatter.BASIC_ISO_DATE)
            } catch (_: DateTimeParseException) {
                null
            }

        private const val UNTIL_DATE_LENGTH = 8
        private val KNOWN_PARTS = setOf("FREQ", "INTERVAL", "BYDAY", "COUNT", "UNTIL", "WKST")
        private val DAYS =
            mapOf(
                "MO" to DayOfWeek.MONDAY,
                "TU" to DayOfWeek.TUESDAY,
                "WE" to DayOfWeek.WEDNESDAY,
                "TH" to DayOfWeek.THURSDAY,
                "FR" to DayOfWeek.FRIDAY,
                "SA" to DayOfWeek.SATURDAY,
                "SU" to DayOfWeek.SUNDAY,
            )
    }
}
