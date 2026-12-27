// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.list

import org.prauga.notes.core.model.Entry

internal sealed interface TaskListEvent {
    data class SetDone(val id: Long, val done: Boolean) : TaskListEvent

    /** Puts a task back as it was before it was ticked, including a repeating task's due date. */
    data class UndoDone(val previous: Entry) : TaskListEvent

    data class UndoTrash(val id: Long) : TaskListEvent

    data class TrashNoticeShown(val id: Long) : TaskListEvent

    data class QuickAdd(val text: String) : TaskListEvent

    data object ToggleCompleted : TaskListEvent

    data object Retry : TaskListEvent

    data object DiscardedUntitledShown : TaskListEvent
}
