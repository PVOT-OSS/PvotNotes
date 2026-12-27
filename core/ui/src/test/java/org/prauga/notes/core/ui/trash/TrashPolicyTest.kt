// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.trash

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class TrashPolicyTest {
    private val deleted = Instant.parse("2026-12-25T10:00:00Z")

    @Test
    fun aNoteDeletedJustNowHasThirtyDaysLeft() {
        assertEquals(30, TrashPolicy.daysLeft(deleted, deleted))
    }

    @Test
    fun aPartDayCountsAsADay() {
        assertEquals(
            1,
            TrashPolicy.daysLeft(deleted, deleted.plus(Duration.ofDays(29).plusHours(5))),
        )
    }

    @Test
    fun anOverdueNoteHasNoDaysLeft() {
        assertEquals(0, TrashPolicy.daysLeft(deleted, deleted.plus(Duration.ofDays(31))))
    }
}
