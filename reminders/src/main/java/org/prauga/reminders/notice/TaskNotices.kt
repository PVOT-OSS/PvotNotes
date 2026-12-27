// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.notice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A task the editor moved to Recently deleted on its way out, for the list to offer Undo. */
internal class TaskNotices {
    private val last = MutableStateFlow<Long?>(null)
    val trashed: StateFlow<Long?> = last.asStateFlow()

    fun postTrashed(id: Long) {
        last.value = id
    }

    fun handled(id: Long) {
        last.compareAndSet(id, null)
    }
}
