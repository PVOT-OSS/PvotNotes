// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.home

import org.prauga.notes.core.data.CollectionCount

internal data class HomeState(val insights: JournalInsights, val journals: List<CollectionCount>) {
    val allEntries: Int
        get() = journals.sumOf { it.count }
}
