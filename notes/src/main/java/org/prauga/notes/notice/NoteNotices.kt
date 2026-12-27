// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.notice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the editor did to a note on its way out, for the screen it returns to to offer Undo. */
internal class NoteNotices {
    private val last = MutableStateFlow<NoteNotice?>(null)
    val latest: StateFlow<NoteNotice?> = last.asStateFlow()

    fun post(notice: NoteNotice) {
        last.value = notice
    }

    fun handled(notice: NoteNotice) {
        last.compareAndSet(notice, null)
    }
}
