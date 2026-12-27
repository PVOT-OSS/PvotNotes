// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.reminders.trash

import kotlinx.coroutines.flow.first
import org.prauga.notes.core.data.EntryRepository
import org.prauga.reminders.alarm.ReminderNotifier
import org.prauga.reminders.alarm.ReminderScheduler

/** Moves tasks in and out of Recently deleted together with their alarms and notifications. */
internal class TaskTrash(
    private val repository: EntryRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
) {
    suspend fun moveToTrash(id: Long) {
        val task = repository.getEntry(id) ?: return
        repository.moveToTrash(id)
        (listOf(task) + repository.observeChildren(task.uid).first()).forEach {
            scheduler.clearSnooze(it.id)
            notifier.cancel(it.id)
        }
        scheduler.sync()
    }

    suspend fun restore(id: Long) {
        repository.restore(id)
        scheduler.sync()
    }
}
