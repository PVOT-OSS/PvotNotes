// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.editor

import org.prauga.notes.core.model.Entry
import org.prauga.notes.core.model.EntryTime

internal sealed interface TaskEditorEffect {
    data object Closed : TaskEditorEffect

    data class SubtaskRemoved(val subtask: Entry) : TaskEditorEffect

    data class DateRemoved(val due: EntryTime, val rrule: String?, val alarms: List<Int>) :
        TaskEditorEffect
}
