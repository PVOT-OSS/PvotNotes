// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.notes.core.ui.trash

sealed interface RecentlyDeletedEvent {
    data class Restore(val id: Long) : RecentlyDeletedEvent

    data class DeleteForever(val id: Long) : RecentlyDeletedEvent

    data object Empty : RecentlyDeletedEvent

    data object Retry : RecentlyDeletedEvent
}
