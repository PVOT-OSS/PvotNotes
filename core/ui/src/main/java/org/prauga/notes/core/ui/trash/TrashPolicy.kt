// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.trash

import java.time.Duration
import java.time.Instant

object TrashPolicy {
    val KeepFor: Duration = Duration.ofDays(30)

    fun daysLeft(deletedAt: Instant, now: Instant): Int {
        val left = Duration.between(now, deletedAt.plus(KeepFor))
        return if (left.isNegative) 0
        else ((left.toHours() + HOURS_IN_DAY - 1) / HOURS_IN_DAY).toInt()
    }

    private const val HOURS_IN_DAY = 24L
}
