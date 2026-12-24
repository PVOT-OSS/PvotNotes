// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.trash

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class RecentlyTrashed {
    private val last = MutableStateFlow<Long?>(null)
    val noteId: StateFlow<Long?> = last.asStateFlow()

    fun trashed(id: Long) {
        last.value = id
    }

    fun handled(id: Long) {
        last.compareAndSet(id, null)
    }
}
