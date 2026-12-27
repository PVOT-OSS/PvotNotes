// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.prauga.reminders.editor.Frequency
import org.prauga.reminders.editor.RepeatPreset
import org.prauga.reminders.editor.RepeatRule

class RepeatRuleTest {
    @Test
    fun `reads the frequency, interval and weekdays of common rules`() {
        assertEquals(RepeatRule(Frequency.DAILY), RepeatRule.parse("FREQ=DAILY"))
        assertEquals(
            RepeatRule(Frequency.WEEKLY, 2, listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            RepeatRule.parse("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=TH,MO;WKST=MO"),
        )
    }

    @Test
    fun `reads how many times or until when a rule repeats`() {
        assertEquals(
            RepeatRule(Frequency.MONTHLY, count = 6),
            RepeatRule.parse("FREQ=MONTHLY;COUNT=6"),
        )
        assertEquals(
            RepeatRule(Frequency.YEARLY, until = LocalDate.of(2030, 1, 31)),
            RepeatRule.parse("FREQ=YEARLY;UNTIL=20300131T235959Z"),
        )
    }

    @Test
    fun `leaves rules it can't put into words`() {
        assertNull(RepeatRule.parse("FREQ=MONTHLY;BYMONTHDAY=15"))
        assertNull(RepeatRule.parse("FREQ=MONTHLY;BYDAY=1MO"))
        assertNull(RepeatRule.parse("FREQ=HOURLY"))
        assertNull(RepeatRule.parse("FREQ=DAILY;INTERVAL=0"))
        assertNull(RepeatRule.parse("FREQ=DAILY;UNTIL=soon"))
        assertNull(RepeatRule.parse("garbage"))
    }

    @Test
    fun `matches a synced rule to the preset it means`() {
        assertEquals(RepeatPreset.NONE, RepeatPreset.of(null))
        assertEquals(
            RepeatPreset.WEEKDAYS,
            RepeatPreset.of("FREQ=WEEKLY;WKST=MO;BYDAY=FR,TH,WE,TU,MO"),
        )
        assertEquals(RepeatPreset.DAILY, RepeatPreset.of("FREQ=DAILY;INTERVAL=1"))
        assertNull(RepeatPreset.of("FREQ=DAILY;INTERVAL=2"))
        assertNull(RepeatPreset.of("FREQ=MONTHLY;BYMONTHDAY=15"))
    }
}
