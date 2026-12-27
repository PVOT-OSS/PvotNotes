// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.journal.notice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The entry the editor moved to Recently deleted on its way out, for the feed to offer Undo. */
internal class EntryNotices {
    private val last = MutableStateFlow<Long?>(null)
    val trashed: StateFlow<Long?> = last.asStateFlow()

    fun postTrashed(id: Long) {
        last.value = id
    }

    fun handled(id: Long) {
        last.compareAndSet(id, null)
    }
}
