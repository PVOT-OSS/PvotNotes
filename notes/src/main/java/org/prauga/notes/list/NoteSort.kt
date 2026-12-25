// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.list

import androidx.annotation.StringRes
import org.prauga.notes.R
import org.prauga.notes.core.model.Entry

internal enum class NoteSort(@StringRes val label: Int, val order: Comparator<Entry>) {
    MODIFIED(R.string.sort_modified, compareByDescending { it.lastModified }),
    CREATED(R.string.sort_created, compareByDescending { it.created }),
    TITLE(R.string.sort_title, compareBy(String.CASE_INSENSITIVE_ORDER) { it.summary.trim() }),
}

/** The notes the list shows: archived ones left out, pinned ones first, the rest in [sort] order. */
internal fun List<Entry>.arranged(sort: NoteSort): List<Entry> =
    filterNot { it.archived }.sortedWith(compareByDescending<Entry> { it.pinned }.then(sort.order))
