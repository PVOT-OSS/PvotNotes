// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.notice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What the editor did on its way out, for the list to tell: a task it moved to Recently deleted, to
 * offer Undo, or a new task it couldn't keep because it had no title.
 */
internal class TaskNotices {
    private val last = MutableStateFlow<Long?>(null)
    val trashed: StateFlow<Long?> = last.asStateFlow()

    fun postTrashed(id: Long) {
        last.value = id
    }

    fun handled(id: Long) {
        last.compareAndSet(id, null)
    }

    private val untitled = MutableStateFlow(false)
    val discardedUntitled: StateFlow<Boolean> = untitled.asStateFlow()

    fun postDiscardedUntitled() {
        untitled.value = true
    }

    fun discardedUntitledShown() {
        untitled.value = false
    }
}
